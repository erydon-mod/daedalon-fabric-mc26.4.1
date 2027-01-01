package com.oliver.daedalon.client.model.obj;

import com.oliver.daedalon.Daedalon;
import com.oliver.daedalon.block.ClassicalStatueBlock;
import com.oliver.daedalon.block.BustBlock;
import com.oliver.daedalon.block.CapitalBlock;
import com.oliver.daedalon.block.CorbelBlock;
import com.oliver.daedalon.block.BenchBlock;
import com.oliver.daedalon.block.AnthophorosBlock;
import com.oliver.daedalon.block.AnthophorosFillProfile;
import com.oliver.daedalon.block.FriezeBlock;
import com.oliver.daedalon.block.PanelBlock;
import com.oliver.daedalon.block.FixedDecorBlock;
import com.oliver.daedalon.block.LouterionBasinBlock;
import com.oliver.daedalon.block.LanternBlock;
import com.oliver.daedalon.block.FountainBasinBlock;
import com.oliver.daedalon.block.FountainBowlModel;
import com.oliver.daedalon.block.PlinthBlock;
import com.oliver.daedalon.block.UrnBlock;
import com.oliver.daedalon.item.OlympianGodItem;
import com.oliver.daedalon.registry.ModBlocks;
import com.oliver.daedalon.registry.DecorMetal;
import com.oliver.daedalon.registry.ArchitecturalFinish;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.Mesh;
import net.minecraft.world.level.block.Block;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.world.level.block.state.BlockState;
import com.oliver.daedalon.block.MonopterosBlock;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.UnbakedExtraModel;
import net.fabricmc.fabric.api.client.model.loading.v1.FabricModelManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.function.Function;

/**
 * Loads Daedalon OBJ-mesh model families. Each source OBJ is parsed and
 * baked once per resource reload; material variants only retain their atlas
 * sprites and item-display metadata.
 */
public final class ObjMeshModelLoadingPlugin {
    public static final String SPARTAN_BLOCK_PREFIX = "statue_spartan_promachos_";
    public static final List<String> URN_SHAPES = Arrays.stream(UrnBlock.UrnStyle.values())
            .map(UrnBlock.UrnStyle::resourceStem)
            .toList();

    private static final List<String> MATERIALS = List.of(
            "aganite",
            "aterzon",
            "borealis",
            "brectite",
            "calacattum",
            "chalstrom",
            "chrysonyx",
            "etruscus",
            "gelastrum",
            "glacium",
            "hesperion",
            "imperium",
            "kylorion",
            "kelastrion",
            "latmion",
            "laurentium",
            "mielonyx",
            "nerium",
            "noxoplis",
            "porphyros",
            "psamatheon",
            "portorium",
            "rosinium",
            "sanguenite",
            "selenephos",
            "solistra",
            "striatus"
    );
    private static final Identifier BRONZE_TEXTURE = id("block/bronze");
    private static final Identifier SILVER_TEXTURE = id("block/silver");
    private static final Identifier WATER_STILL_TEXTURE = Identifier.fromNamespaceAndPath(
            "minecraft",
            "block/water_still"
    );

    private static final List<MeshFamily> FAMILIES = createFamilies();

    private ObjMeshModelLoadingPlugin() {
    }

    static boolean usesMetalTexture(Identifier textureId) {
        return BRONZE_TEXTURE.equals(textureId) || SILVER_TEXTURE.equals(textureId);
    }

    private static final ExtraModelKey<Map<Identifier, BlockStateModel>> ATTACHMENTS =
            ExtraModelKey.create(() -> "daedalon:attachments");

    static BlockStateModel attachment(Identifier id) {
        return ((FabricModelManager) Minecraft.getInstance().getModelManager()).getModel(ATTACHMENTS).get(id);
    }

    public static void register() {
        PreparableModelLoadingPlugin.register((shared, executor) -> {
            var jobs = activeFamilies().stream().map(family -> load(family, shared.resourceManager(), executor)).toList();
            return PreparedModels.collect(jobs);
        }, ObjMeshModelLoadingPlugin::initialize);
    }

    /** Publish a complete immutable reload in registration order, independently of worker order. */
    static final class PreparedModels {
        private PreparedModels() {}

        static <T> CompletableFuture<List<T>> collect(List<CompletableFuture<List<T>>> jobs) {
            return CompletableFuture.allOf(jobs.toArray(CompletableFuture[]::new))
                    .thenApply(ignored -> jobs.stream().flatMap(job -> job.join().stream()).toList());
        }
    }

    public static List<String> blockIds() {
        List<String> result = new ArrayList<>();
        for (MeshFamily family : activeFamilies()) {
            result.addAll(family.variants().stream()
                    .filter(MeshVariant::publicBlockModel)
                    .map(MeshVariant::sourceBlockId)
                    .toList());
        }
        return List.copyOf(result);
    }

    public static Identifier fountainBowlModelId(PlinthBlock plinth) {
        return fountainBowlModelId(plinth, plinth.style().fountainBowlStyle());
    }

    public static Identifier fountainBowlModelId(PlinthBlock plinth,
                                                 FountainBowlModel.Style style) {
        return id(internalFountainBowlModelPath(
                plinth.fountainMaterialKey(),
                style
        ));
    }

    private static List<MeshFamily> activeFamilies() {
        return FAMILIES.stream()
                .filter(family -> family.variants().stream()
                        .anyMatch(variant -> ModBlocks.blocksById()
                                .containsKey(id(variant.sourceBlockId()))
                                || variant.sourceBlockId().equals("lantern_chain") && ModBlocks.lanternChain()!=null
                                || variant.inventoryModelId() != null
                                && BuiltInRegistries.ITEM.containsKey(id(variant.sourceBlockId()))))
                .toList();
    }

    private static CompletableFuture<List<PreparedModel>> load(MeshFamily family,
                                                           ResourceManager resourceManager,
                                                           Executor executor) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                ObjMeshDefinition definition = ObjMeshDefinition.load(resourceManager, family.definitionResource());
                ObjMeshData data = ObjMeshParser.parse(resourceManager, definition);
                if (data.triangulatedNgonCount() > 0) {
                    Daedalon.LOGGER.warn(
                            "[Daedalon OBJ Mesh] {} fan-triangulated {} n-gons into {} triangles",
                            data.objId(),
                            data.triangulatedNgonCount(),
                            data.triangulatedNgonTriangleCount()
                    );
                }

                ObjMeshDefinition itemDefinition = family.itemDefinitionResource() == null ? null
                        : ObjMeshDefinition.load(resourceManager, family.itemDefinitionResource());
                ObjMeshData itemData = itemDefinition == null ? null
                        : ObjMeshParser.parse(resourceManager, itemDefinition);
                SharedGeometry geometry = new SharedGeometry(
                        definition,
                        data,
                        family.variants().size(),
                        family.variants().get(0).worldTexturePhase(),
                        itemDefinition,
                        itemData
                );
                List<PreparedModel> prepared = new ArrayList<>(family.variants().size());
                for (MeshVariant variant : family.variants()) {
                    prepared.add(new PreparedModel(family.displayModel(), variant, geometry));
                }
                Daedalon.LOGGER.debug(
                        "[Daedalon OBJ Mesh] prepared {} {} material models from one parsed OBJ",
                        prepared.size(),
                        family.displayName()
                );
                return prepared;
            } catch (IOException exception) {
                throw new CompletionException(
                        "Unable to prepare Daedalon " + family.displayName() + " OBJ mesh variants: " + exception.getMessage(),
                        exception
                );
            }
        }, executor);
    }

    private static void initialize(List<PreparedModel> prepared, ModelLoadingPlugin.Context context) {
        // Index once per reload instead of asking every family to resolve every vanilla model.
        Map<Identifier, PreparedModel> items = new LinkedHashMap<>();
        Map<Block, Map<Identifier, PreparedModel>> blocks = new java.util.IdentityHashMap<>();
        List<PreparedModel> attachments = new ArrayList<>();
        for (var model : prepared) {
            var variant = model.variant;
            if (variant.inventoryModelId() != null) items.put(variant.inventoryModelId(), model);
            var block = variant.sourceBlockId().equals("lantern_chain")
                    ? ModBlocks.lanternChain() : ModBlocks.blocksById().get(id(variant.sourceBlockId()));
            if (variant.containedWater() || block == ModBlocks.lanternChain()) attachments.add(model);
            if (block != null && !variant.containedWater())
                blocks.computeIfAbsent(block, ignored -> new LinkedHashMap<>()).put(variant.modelId(), model);
        }
        blocks.forEach((block, choices) -> context.registerBlockStateResolver(block, resolver -> {
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                var model = choices.values().iterator().next();
                if (choices.size() > 1) {
                    int width = block instanceof MonopterosBlock ? state.getValue(MonopterosBlock.DIAMETER).metres
                            : state.getValue(BenchBlock.WIDTH);
                    int standard = block instanceof MonopterosBlock ? 6 : BenchBlock.DEFAULT_WIDTH;
                    String path = model.variant.sourceBlockId();
                    model = choices.get(id(width == standard ? "mesh/" + path : "mesh/internal/" + path + "_" + width + "m"));
                }
                resolver.setModel(state, Objects.requireNonNull(model));
            }
        }));
        context.addModel(ATTACHMENTS, new UnbakedExtraModel<>() {
            @Override public void resolveDependencies(ResolvableModel.Resolver resolver) {
                for (var model : attachments) model.resolveDependencies(resolver);
            }
            @Override public Map<Identifier, BlockStateModel> bake(ModelBaker baker) {
                Map<Identifier, BlockStateModel> baked = new LinkedHashMap<>();
                for (var model : attachments) baked.put(model.variant.modelId(), model.bake(baker));
                return Map.copyOf(baked);
            }
        });
        context.modifyItemModelAfterBake().register((original, info) -> {
            var model = items.get(info.itemId());
            return model == null ? original : model.bake(info.bakingContext().blockModelBaker()).itemModel();
        });
    }

    private static List<MeshVariant> createSpartanVariants() {
        List<MeshVariant> variants = new ArrayList<>(MATERIALS.size() * 2 + 1);
        for (String material : MATERIALS) {
            variants.add(variant(SPARTAN_BLOCK_PREFIX + material, SPARTAN_BLOCK_PREFIX + material));
            variants.add(variant(SPARTAN_BLOCK_PREFIX + material + "_aged", SPARTAN_BLOCK_PREFIX + material + "_aged"));
        }
        return withMetals(variants, "spartan_promachos_statue", WorldTexturePhase.detailedSurface());
    }

    private static List<MeshVariant> createZeusVariants() {
        List<MeshVariant> variants = new ArrayList<>(MATERIALS.size() * 2 + 1);
        for (String material : MATERIALS) {
            variants.add(variant(
                    material + "_zeus_statue",
                    SPARTAN_BLOCK_PREFIX + material
            ));
            variants.add(variant(
                    material + "_aged_zeus_statue",
                    SPARTAN_BLOCK_PREFIX + material + "_aged"
            ));
        }
        return withMetals(variants, "zeus_statue", WorldTexturePhase.detailedSurface());
    }

    private static List<MeshFamily> createFamilies() {
        List<MeshFamily> families = new ArrayList<>();
        families.add(new MeshFamily(
                "Spartan Promachos",
                id("models/mesh/statue_spartan_promachos.json"),
                id("block/mesh/statue_spartan_promachos_display"),
                createSpartanVariants()
        ));
        families.add(new MeshFamily(
                "Zeus Statue",
                id("models/mesh/zeus_statue.json"),
                id("block/mesh/zeus_statue_display"),
                createZeusVariants()
        ));
        families.add(new MeshFamily(
                "Olympian God Medallion",
                id("models/mesh/olympian_god_medallion.json"),
                id("item/olympian_god_display"),
                createOlympianGodItemVariants()
        ));
        for (ClassicalStatueBlock.Style style : ClassicalStatueBlock.Style.values()) {
            families.add(new MeshFamily(
                    style.displayName() + " Statue",
                    id("models/mesh/" + style.subjectId() + "_statue.json"),
                    // These three prepared meshes face north; their item view must show that front.
                    id("block/mesh/" + switch (style) {
                        case HERMES, HEPHAESTUS, HESTIA -> "statue_north_display";
                        default -> "zeus_statue_display";
                    }),
                    createClassicalStatueVariants(style.subjectId())
            ));
        }
        for (BustBlock.Style style : BustBlock.Style.values()) {
            families.add(new MeshFamily(
                    style.displayName() + " Bust",
                    id("models/mesh/" + style.resourceStem() + ".json"),
                    // Hestia's prepared mesh faces north; the other busts face south.
                    id("block/mesh/" + (style == BustBlock.Style.HESTIA ? "bust_hestia_display" : "bust_display")),
                    createBustVariants(style.subjectId())
            ));
        }
        for (UrnBlock.UrnStyle style : UrnBlock.UrnStyle.values()) {
            families.add(createUrnFamily(style));
        }
        for (CorbelBlock.Style style : CorbelBlock.Style.values()) {
            families.add(new MeshFamily(
                    style.displayName() + " Corbel",
                    id("models/mesh/" + style.resourceStem() + ".json"),
                    id("block/mesh/corbel_display"),
                    createCorbelVariants(style.styleId())
            ));
        }
        for (CapitalBlock.Style style : CapitalBlock.Style.values()) {
            families.add(new MeshFamily(
                    style.displayName() + " Capital",
                    id("models/mesh/" + style.resourceStem() + ".json"),
                    id("block/mesh/capital_display"),
                    createArchitecturalVariants(style.styleId(), "capital")
            ));
        }
        for (FixedDecorBlock.Style style : FixedDecorBlock.Style.values()) {
            families.add(new MeshFamily(
                    style.displayName(),
                    id("models/mesh/" + style.resourceStem() + ".json"),
                    style.isFinial()
                            ? id("block/mesh/finial_display")
                            : id("block/mesh/decor_display"),
                    style.isFinial()
                            ? withMetals(createDetailedVariants(style.idSuffix()), style.idSuffix(), WorldTexturePhase.detailedSurface())
                            : createDetailedVariants(style.idSuffix())
            ));
        }
        for (FountainBasinBlock.Style style : FountainBasinBlock.Style.values()) {
            families.add(new MeshFamily(
                    style.displayName(),
                    id("models/mesh/" + style.resourceStem() + ".json"),
                    id("block/mesh/fountain_basin_display"),
                    createDetailedVariants(style.idSuffix())
            ));
        }
        for (FountainBowlModel.Style style : FountainBowlModel.Style.values()) {
            families.add(new MeshFamily(
                    "Internal " + style.id() + " fountain bowls",
                    id("models/mesh/" + style.resourceStem() + ".json"),
                    id("block/mesh/fountain_bowl_display"),
                    createInternalFountainBowlVariants(style)
            ));
        }
        families.add(new MeshFamily(
                "Krene Fountain",
                id("models/mesh/fountain_krene.json"),
                id("block/mesh/krene_display"),
                createDetailedVariants("krene_fountain")
        ));
        families.add(new MeshFamily(
                "Obeliskos Monument",
                id("models/mesh/monument_obeliskos.json"),
                id("block/mesh/monument_display"),
                withBronze(
                        createDetailedVariants("obeliskos_monument"),
                        "bronze_obeliskos_monument",
                        WorldTexturePhase.detailedSurface()
                )
        ));
        for (PlinthBlock.Style style : PlinthBlock.Style.values()) {
            families.add(new MeshFamily(
                    style.displayName() + " Plinth",
                    id("models/mesh/" + style.resourceStem() + ".json"),
                    id("block/mesh/plinth_display"),
                    withMetals(createDetailedVariants(style.styleId() + "_plinth"),
                            style.styleId() + "_plinth", WorldTexturePhase.detailedSurface())
            ));
        }
        for (int diameter : new int[]{4, 6, 8}) {
            List<MeshVariant> variants = withBronze(createDetailedVariants("monopteros_dome"),
                    "bronze_monopteros_dome", WorldTexturePhase.detailedSurface());
            if (diameter != 6) {
                variants = variants.stream().map(variant -> new MeshVariant(
                        id("mesh/internal/" + variant.sourceBlockId() + "_" + diameter + "m"),
                        null, null, null, variant.textureId(), variant.particleTextureId(),
                        variant.worldTexturePhase(), variant.sourceBlockId(), false, false)).toList();
            }
            families.add(new MeshFamily("Monopteros " + diameter + "m",
                    id("models/mesh/monopteros_" + diameter + "m.json"),
                    id("block/mesh/monopteros_display"), variants));
        }
        for (String bench : List.of("exedra", "hedra", "anthophoros_planter")) {
            String mesh = bench.equals("anthophoros_planter") ? "anthophoros" : bench;
            for (int width = 2; width <= 4; width++) {
                families.add(new MeshFamily(
                        bench + " " + width + "m",
                        id("models/mesh/" + mesh + "_" + width + "m.json"),
                        id("block/mesh/" + mesh + "_display"),
                        createBenchVariants(bench, width),
                        width == BenchBlock.DEFAULT_WIDTH ? id("models/mesh/" + mesh + "_item.json") : null
                ));
            }
        }
        for (PanelBlock.Style style : PanelBlock.Style.values()) {
            families.add(new MeshFamily(style.id(),id("models/mesh/"+style.meshName()+".json"),
                    id("block/mesh/gothic_panel_display"),createCarvedArchitecturalVariants(style.id())));
        }
        for (FriezeBlock.Style style : FriezeBlock.Style.values()) {
            String family=style.id()+"_frieze";
            families.add(new MeshFamily(family,
                    id("models/mesh/"+family+".json"),
                    id("block/mesh/"+family+"_display"),
                    createCarvedArchitecturalVariants(family)));
        }
        for (LanternBlock.Style style : LanternBlock.Style.values()) {
            families.add(new MeshFamily(style.id()+" lantern",
                    id("models/mesh/lantern_"+style.id()+".json"),id("block/mesh/lantern_display"),
                    createLanternVariants(style.id()+"_lantern")));
        }
        Identifier lead=id("block/lantern_lead");
        families.add(new MeshFamily("shared lantern suspension",id("models/mesh/lantern_suspension.json"),
                id("block/mesh/lantern_display"),List.of(new MeshVariant(
                id("mesh/internal/lantern_suspension"),null,null,null,lead,lead,
                WorldTexturePhase.blockSurface(),"lantern_chain",false,false))));
        return List.copyOf(families);
    }

    private static List<MeshVariant> createOlympianGodItemVariants() {
        // These aliases render registered selector items, never placed blocks.
        return withMetals(createDetailedVariants(OlympianGodItem.ID_SUFFIX),
                OlympianGodItem.ID_SUFFIX, WorldTexturePhase.detailedSurface()).stream()
                .map(variant -> new MeshVariant(variant.modelId(), variant.inventoryModelId(),
                        variant.itemFileModelId(), variant.plainItemModelId(), variant.textureId(),
                        variant.particleTextureId(), variant.worldTexturePhase(),
                        variant.sourceBlockId(), false, false))
                .toList();
    }

    private static List<MeshVariant> createBenchVariants(String bench, int width) {
        List<MeshVariant> variants = createDetailedVariants(bench);
        if (bench.equals("anthophoros_planter")) {
            variants = withBronze(variants, "bronze_anthophoros_planter", WorldTexturePhase.detailedSurface());
        }
        if (width == BenchBlock.DEFAULT_WIDTH) {
            return variants;
        }
        // Only the default width owns the item aliases and public block list.
        // The other widths share their own geometry across the same materials.
        return variants.stream().map(variant -> new MeshVariant(
                id("mesh/internal/" + variant.sourceBlockId() + "_" + width + "m"),
                null, null, null,
                variant.textureId(), variant.particleTextureId(),
                variant.worldTexturePhase(), variant.sourceBlockId(), false, false
        )).toList();
    }

    private static List<MeshVariant> createClassicalStatueVariants(String subjectId) {
        List<MeshVariant> variants = new ArrayList<>(MATERIALS.size() * 2 + 1);
        for (String material : MATERIALS) {
            variants.add(variant(
                    material + "_" + subjectId + "_statue",
                    SPARTAN_BLOCK_PREFIX + material
            ));
            variants.add(variant(
                    material + "_aged_" + subjectId + "_statue",
                    SPARTAN_BLOCK_PREFIX + material + "_aged"
            ));
        }
        return withMetals(variants, subjectId + "_statue", WorldTexturePhase.detailedSurface());
    }

    private static List<MeshVariant> createBustVariants(String subjectId) {
        List<MeshVariant> variants = new ArrayList<>(MATERIALS.size() * 2 + 1);
        for (String material : MATERIALS) {
            variants.add(variant(
                    material + "_" + subjectId + "_bust",
                    SPARTAN_BLOCK_PREFIX + material
            ));
            variants.add(variant(
                    material + "_aged_" + subjectId + "_bust",
                    SPARTAN_BLOCK_PREFIX + material + "_aged"
            ));
        }
        return withMetals(variants, subjectId + "_bust", WorldTexturePhase.detailedSurface());
    }

    private static MeshFamily createUrnFamily(UrnBlock.UrnStyle style) {
        return new MeshFamily(
                style.displayName() + " Urn",
                id("models/mesh/" + style.resourceStem() + ".json"),
                id("block/mesh/" + style.resourceStem() + "_display"),
                createUrnVariants(style.shapeId())
        );
    }

    private static List<MeshVariant> createUrnVariants(String shapeId) {
        List<MeshVariant> variants = new ArrayList<>(MATERIALS.size() * 2 + 1);
        for (String material : MATERIALS) {
            variants.add(urnVariant(
                    material + "_" + shapeId + "_urn",
                    material + "_block"
            ));
            variants.add(urnVariant(
                    material + "_aged_" + shapeId + "_urn",
                    material + "_block_aged"
            ));
        }
        return withMetals(variants, shapeId + "_urn", WorldTexturePhase.urnSurface());
    }

    private static List<MeshVariant> withMetals(List<MeshVariant> variants, String suffix,
                                               WorldTexturePhase.Layout layout) {
        List<MeshVariant> result = new ArrayList<>(variants.size() + DecorMetal.values().length);
        result.addAll(variants);
        for (DecorMetal metal : DecorMetal.values()) {
            result.add(metalVariant(metal, metal.id() + "_" + suffix, layout));
        }
        return List.copyOf(result);
    }

    private static List<MeshVariant> withBronze(
            List<MeshVariant> variants,
            String blockId,
            WorldTexturePhase.Layout layout
    ) {
        List<MeshVariant> result = new ArrayList<>(variants.size() + 1);
        result.addAll(variants);
        result.add(bronzeVariant(blockId, layout));
        return List.copyOf(result);
    }

    private static MeshVariant bronzeVariant(
            String blockId,
            WorldTexturePhase.Layout layout
    ) {
        return metalVariant(DecorMetal.BRONZE, blockId, layout);
    }

    private static MeshVariant metalVariant(DecorMetal metal, String blockId,
                                            WorldTexturePhase.Layout layout) {
        Identifier texture = metal == DecorMetal.BRONZE ? BRONZE_TEXTURE : SILVER_TEXTURE;
        return new MeshVariant(
                id("mesh/" + blockId),
                id(blockId),
                id("item/" + blockId),
                id(blockId),
                texture,
                texture,
                layout,
                blockId,
                true,
                false
        );
    }

    private static List<MeshVariant> createMaterialVariants(String shape) {
        List<MeshVariant> variants = new ArrayList<>(MATERIALS.size() * 2);
        for (String material : MATERIALS) {
            variants.add(variant(material + "_" + shape, material + "_block"));
            variants.add(variant(material + "_" + shape + "_aged", material + "_block_aged"));
        }
        return List.copyOf(variants);
    }

    private static List<MeshVariant> createArchitecturalVariants(
            String styleId,
            String form
    ) {
        List<MeshVariant> variants = new ArrayList<>(MATERIALS.size() * 2);
        for (String material : MATERIALS) {
            variants.add(variant(
                    material + "_" + styleId + "_" + form,
                    material + "_block"
            ));
            variants.add(variant(
                    material + "_aged_" + styleId + "_" + form,
                    material + "_block_aged"
            ));
        }
        return List.copyOf(variants);
    }

    private static List<MeshVariant> createCorbelVariants(String styleId) {
        List<MeshVariant> variants = new ArrayList<>(MATERIALS.size() * 2);
        for (String material : MATERIALS) {
            variants.add(variant(
                    material + "_" + styleId + "_corbel",
                    SPARTAN_BLOCK_PREFIX + material
            ));
            variants.add(variant(
                    material + "_aged_" + styleId + "_corbel",
                    SPARTAN_BLOCK_PREFIX + material + "_aged"
            ));
        }
        return withMetals(variants, styleId + "_corbel", WorldTexturePhase.detailedSurface());
    }

    private static List<MeshVariant> createDetailedVariants(String idSuffix) {
        List<MeshVariant> variants = new ArrayList<>(MATERIALS.size() * 2);
        for (String material : MATERIALS) {
            variants.add(variant(material + "_" + idSuffix, SPARTAN_BLOCK_PREFIX + material));
            variants.add(variant(
                    material + "_aged_" + idSuffix,
                    SPARTAN_BLOCK_PREFIX + material + "_aged"
            ));
        }
        return List.copyOf(variants);
    }

    private static List<MeshVariant> createLanternVariants(String suffix) {
        return withMetals(createDetailedVariants(suffix), suffix, WorldTexturePhase.blockSurface()).stream().map(v -> new MeshVariant(
                v.modelId(),v.inventoryModelId(),v.itemFileModelId(),v.plainItemModelId(),
                v.textureId(),v.particleTextureId(),WorldTexturePhase.blockSurface(),
                v.sourceBlockId(),v.publicBlockModel(),v.containedWater())).toList();
    }

    private static List<MeshVariant> createCarvedArchitecturalVariants(String suffix) {
        List<MeshVariant> variants = new ArrayList<>(createDetailedVariants(suffix));
        for (ArchitecturalFinish finish : ArchitecturalFinish.values()) {
            if (suffix.endsWith("_wall_panel") && !finish.supportsPanel()) continue;
            String blockId = finish.id() + "_" + suffix;
            Identifier texture = id("block/" + finish.id());
            variants.add(new MeshVariant(
                    id("mesh/" + blockId),
                    id(blockId),
                    id("item/" + blockId), id(blockId), texture, texture,
                    WorldTexturePhase.detailedSurface(), blockId, true, false));
        }
        return List.copyOf(variants);
    }

    private static List<MeshVariant> createInternalFountainBowlVariants(
            FountainBowlModel.Style style
    ) {
        List<MeshVariant> variants = new ArrayList<>(MATERIALS.size() * 2);
        for (String material : MATERIALS) {
            for (boolean aged : new boolean[]{false, true}) {
                String materialKey = material + (aged ? "_aged" : "");
                String sourceBlockId = material + (aged ? "_aged" : "")
                        + "_" + style.basinIdSuffix();
                String textureBlockId = SPARTAN_BLOCK_PREFIX + materialKey;
                variants.add(new MeshVariant(
                        id(internalFountainBowlModelPath(materialKey, style)),
                        null,
                        null,
                        null,
                        id("block/" + textureBlockId),
                        id("block/" + baseTextureBlockId(textureBlockId)),
                        WorldTexturePhase.detailedSurface(),
                        sourceBlockId,
                        false,
                        true
                ));
            }
        }
        return List.copyOf(variants);
    }

    private static String internalFountainBowlModelPath(
            String materialKey,
            FountainBowlModel.Style style
    ) {
        return "mesh/internal/" + materialKey + "_" + style.resourceStem();
    }

    private static MeshVariant variant(String blockId, String textureBlockId) {
        boolean detailedSurface = textureBlockId.startsWith(SPARTAN_BLOCK_PREFIX);
        String repeatTextureBlockId = detailedSurface
                ? textureBlockId
                : detailedTextureBlockId(textureBlockId);
        return new MeshVariant(
                id("mesh/" + blockId),
                id(blockId),
                id("item/" + blockId),
                id(blockId),
                id("block/" + repeatTextureBlockId),
                id("block/" + baseTextureBlockId(textureBlockId)),
                detailedSurface
                        ? WorldTexturePhase.detailedSurface()
                        : WorldTexturePhase.blockSurface(),
                blockId,
                true,
                false
        );
    }

    private static MeshVariant urnVariant(String blockId, String textureBlockId) {
        return new MeshVariant(
                id("mesh/" + blockId),
                id(blockId),
                id("item/" + blockId),
                id(blockId),
                id("block/" + detailedTextureBlockId(textureBlockId)),
                id("block/" + textureBlockId),
                WorldTexturePhase.urnSurface(),
                blockId,
                true,
                false
        );
    }

    private static String detailedTextureBlockId(String textureBlockId) {
        String baseTextureBlockId = baseTextureBlockId(textureBlockId);
        boolean aged = baseTextureBlockId.endsWith("_block_aged");
        String material = aged
                ? baseTextureBlockId.substring(0, baseTextureBlockId.length() - "_block_aged".length())
                : baseTextureBlockId.substring(0, baseTextureBlockId.length() - "_block".length());
        return SPARTAN_BLOCK_PREFIX + material + (aged ? "_aged" : "");
    }

    private static String baseTextureBlockId(String textureBlockId) {
        if (!textureBlockId.startsWith(SPARTAN_BLOCK_PREFIX)) {
            if (!textureBlockId.endsWith("_block") && !textureBlockId.endsWith("_block_aged")) {
                throw new IllegalArgumentException("Unsupported Daedalon material texture " + textureBlockId);
            }
            return textureBlockId;
        }
        String material = textureBlockId.substring(SPARTAN_BLOCK_PREFIX.length());
        boolean aged = material.endsWith("_aged");
        if (aged) {
            material = material.substring(0, material.length() - "_aged".length());
        }
        return material + "_block" + (aged ? "_aged" : "");
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Daedalon.MOD_ID, path);
    }

    private record MeshVariant(Identifier modelId,
                               Identifier inventoryModelId,
                               Identifier itemFileModelId,
                               Identifier plainItemModelId,
                               Identifier textureId,
                               Identifier particleTextureId,
                               WorldTexturePhase.Layout worldTexturePhase,
                               String sourceBlockId,
                               boolean publicBlockModel,
                               boolean containedWater) {
    }

    private record MeshFamily(String displayName,
                              Identifier definitionResource,
                              Identifier displayModel,
                              List<MeshVariant> variants,
                              Identifier itemDefinitionResource) {
        private MeshFamily(String displayName, Identifier definitionResource,
                           Identifier displayModel, List<MeshVariant> variants) {
            this(displayName, definitionResource, displayModel, variants, null);
        }

        private MeshFamily {
            variants = List.copyOf(variants);
            if (variants.isEmpty()) {
                throw new IllegalArgumentException("OBJ mesh family must contain material variants");
            }
            WorldTexturePhase.Layout layout = variants.get(0).worldTexturePhase();
            if (variants.stream().anyMatch(variant -> !variant.worldTexturePhase().equals(layout))) {
                throw new IllegalArgumentException("OBJ mesh family variants must share one repeat-sheet layout");
            }
        }
    }

    private static final class SharedGeometry {
        private final ObjMeshDefinition definition;
        private final Map<String, Identifier> materialTextures;
        private final int modelCount;
        private final WorldTexturePhase.Layout worldTexturePhase;
        private ObjMeshData data;
        private final ObjMeshDefinition itemDefinition;
        private ObjMeshData itemData;
        private Mesh itemMesh;
        private ObjMeshBakedModel.GeometryBakeResult baked;

        private SharedGeometry(ObjMeshDefinition definition,
                               ObjMeshData data,
                               int modelCount,
                               WorldTexturePhase.Layout worldTexturePhase,
                               ObjMeshDefinition itemDefinition,
                               ObjMeshData itemData) {
            this.definition = definition;
            this.data = data;
            this.materialTextures = data.materialTextures();
            this.modelCount = modelCount;
            this.worldTexturePhase = worldTexturePhase;
            this.itemDefinition = itemDefinition;
            this.itemData = itemData;
        }

        private synchronized ObjMeshBakedModel.GeometryBakeResult bake() {
            if (baked != null) return baked;
            ObjMeshData sourceData = Objects.requireNonNull(
                    data,
                    "OBJ source data was released before shared geometry was baked"
            );
            baked = ObjMeshBakedModel.bakeGeometry(definition, sourceData, worldTexturePhase);
            data = null;
            if (itemData != null) {
                // One optional small 3D item mesh per family, shared by every material.
                // Placed geometry and the full-detail GUI template still use baked.mesh().
                ObjMeshBakedModel.GeometryBakeResult itemBake =
                        ObjMeshBakedModel.bakeGeometry(itemDefinition, itemData, worldTexturePhase);
                if (!itemBake.materialNames().equals(baked.materialNames())) {
                    throw new IllegalStateException("Item mesh must retain the world's material tags: " + itemDefinition.objId());
                }
                itemMesh = itemBake.mesh();
                itemData = null;
                Daedalon.LOGGER.debug(
                        "[Daedalon OBJ Item] shared item mesh obj={} fabricQuads={} materialModels={}",
                        itemDefinition.objId(), itemBake.emittedQuadCount(), modelCount
                );
            }
            // ItemModel identity now drives vanilla's GUI atlas cache. Skip CPU rasterization.
            String mtl = sourceData.mtlIds().isEmpty() ? "none" : sourceData.mtlIds().toString();
            Daedalon.LOGGER.debug(
                    "[Daedalon OBJ Mesh] shared geometry cache MISS obj={} mtl={} vertices={} uvs={} normals={} triangles={} quads={} triangulatedNgons={} fabricQuads={} materials={} objects={} groups={} originalBounds={} transformedBounds={} parseMs={} bakeMs={} normalMode={} smoothAngle={} uvProjection={} worldTexturePhases={} worldTextureMaxUOffset={} smoothedNormalCorners={} repairedNormals={} repairedUvFaces={} degenerateFaces={} approxVertexBytes={} meshIdentity={} materialModels={}",
                    sourceData.objId(),
                    mtl,
                    sourceData.positions().size(),
                    sourceData.textureCoordinates().size(),
                    sourceData.normals().size(),
                    sourceData.emittedTriangleCount(),
                    sourceData.sourceQuadCount(),
                    sourceData.triangulatedNgonCount(),
                    baked.emittedQuadCount(),
                    sourceData.materialCount(),
                    sourceData.objectCount(),
                    sourceData.groupCount(),
                    sourceData.originalBounds(),
                    baked.transformedBounds(),
                    milliseconds(sourceData.parseNanos()),
                    milliseconds(baked.bakeNanos()),
                    definition.smoothNormals() ? "smoothed" : "imported",
                    definition.smoothAngleDegrees(),
                    definition.uvProjection().configValue(),
                    worldTexturePhase.phaseCount(),
                    worldTexturePhase.maximumUOffset(),
                    baked.smoothedNormalCornerCount(),
                    baked.repairedNormalCount(),
                    baked.repairedUvFaceCount(),
                    baked.degenerateFaceCount(),
                    baked.estimatedVertexBytes(),
                    Integer.toHexString(System.identityHashCode(baked.mesh())),
                    modelCount
            );

            ObjMeshData.Bounds bounds = baked.transformedBounds();
            if (bounds.minX() < 0.0F || bounds.minY() < 0.0F || bounds.minZ() < 0.0F
                    || bounds.maxX() > 1.0F || bounds.maxY() > 1.0F || bounds.maxZ() > 1.0F) {
                Daedalon.LOGGER.debug(
                        "[Daedalon OBJ Mesh] {} extends outside one block at {}; chunk/frustum culling follows the source block position",
                        sourceData.objId(),
                        bounds
                );
            }
            return baked;
        }

        private PlanterContentsSurface planterSurface;

        private synchronized PlanterContentsSurface planterSurface(Function<Material, TextureAtlasSprite> textureGetter) {
            if (planterSurface == null) {
                String path = definition.objId().getPath();
                int width = Integer.parseInt(path.substring(path.lastIndexOf('_') + 1, path.length() - "m.obj".length()));
                TextureAtlasSprite sprite = textureGetter.apply(new Material(
                        id("block/anthophoros_earth_" + width + "m")));
                planterSurface = new PlanterContentsSurface(AnthophorosFillProfile.forWidth(width), sprite);
            }
            return planterSurface;
        }

        private ResolvedMaterials resolveMaterials(ObjMeshBakedModel.GeometryBakeResult geometry,
                                                   Function<Material, TextureAtlasSprite> textureGetter,
                                                   Identifier variantTextureId,
                                                   TextureAtlasSprite variantSprite) {
            List<TextureAtlasSprite> sprites = new ArrayList<>(geometry.materialNames().size());
            List<Identifier> textureIds = new ArrayList<>(geometry.materialNames().size());
            List<Boolean> worldPhaseMaterials = new ArrayList<>(geometry.materialNames().size());
            boolean lantern = LanternMeshParts.isPath(definition.objId().getPath());
            for (String materialName : geometry.materialNames()) {
                // Whole-metal variants include named components such as Diota's handles.
                // Stone variants retain their separately authored bronze handle texture.
                // A metal lantern still has clear glass, flame cards, lead frames and its bronze burner.
                Identifier textureId = usesMetalTexture(variantTextureId) && !lantern ? null : materialTexture(materialName);
                Identifier resolvedTextureId = textureId == null ? variantTextureId : textureId;
                TextureAtlasSprite sprite = textureId == null
                        ? variantSprite
                        : textureGetter.apply(new Material(textureId
                        ));
                sprites.add(sprite);
                textureIds.add(resolvedTextureId);
                // Only the variant sheet is guaranteed to follow the definition's tile layout.
                // Dedicated material sprites such as Diota's 16x16 bronze handles remain fixed.
                worldPhaseMaterials.add(textureId == null && !(lantern && usesMetalTexture(variantTextureId)));
            }
            return new ResolvedMaterials(sprites, textureIds, worldPhaseMaterials);
        }

        private Identifier materialTexture(String materialName) {
            if (materialName.isBlank() || materialName.equals("none")) {
                return null;
            }
            Identifier textureId = definition.materialOverrides().get(materialName);
            return textureId == null ? materialTextures.get(materialName) : textureId;
        }

        private static String milliseconds(long nanos) {
            return String.format(Locale.ROOT, "%.3f", nanos / 1_000_000.0D);
        }
    }

    private static final class PreparedModel implements BlockStateModel.UnbakedRoot {
        private final Identifier displayModel;
        private final MeshVariant variant;
        private final SharedGeometry geometry;
        private ObjMeshBakedModel bakedModel;

        private PreparedModel(Identifier displayModel, MeshVariant variant, SharedGeometry geometry) {
            this.displayModel = displayModel;
            this.variant = variant;
            this.geometry = geometry;
        }

        @Override public void resolveDependencies(ResolvableModel.Resolver resolver) { resolver.markDependency(displayModel); }
        @Override public Object visualEqualityGroup(BlockState state) { return state; }
        @Override public BlockStateModel bake(BlockState state, ModelBaker baker) { return bake(baker); }

        private synchronized ObjMeshBakedModel bake(ModelBaker baker) {
            if (bakedModel != null) return bakedModel;
            var display = baker.getModel(displayModel);
            ItemTransforms metadataModel = display.getTopTransforms();
            Function<Material, TextureAtlasSprite> textureGetter = material -> baker.materials().get(material, display).sprite();
            TextureAtlasSprite materialSprite = textureGetter.apply(new Material(variant.textureId()
            ));
            TextureAtlasSprite particleSprite = textureGetter.apply(new Material(variant.particleTextureId()
            ));
            Block waterBlock = ModBlocks.blocksById().get(id(variant.sourceBlockId()));
            boolean containsWater = variant.containedWater()
                    || waterBlock instanceof FountainBasinBlock
                    || waterBlock instanceof LouterionBasinBlock
                    || waterBlock instanceof AnthophorosBlock;
            TextureAtlasSprite containedWaterSprite = containsWater
                    ? textureGetter.apply(new Material(WATER_STILL_TEXTURE
                    ))
                    : null;
            ObjMeshBakedModel.GeometryBakeResult bakedGeometry = geometry.bake();
            ResolvedMaterials materials = geometry.resolveMaterials(
                    bakedGeometry,
                    textureGetter,
                    variant.textureId(),
                    materialSprite
            );
            bakedModel = ObjMeshBakedModel.materialize(
                    bakedGeometry,
                    geometry.itemMesh,
                    metadataModel,
                    particleSprite,
                    materials.sprites(),
                    materials.worldPhaseMaterials(),
                    variant.worldTexturePhase(),
                    materials.textureIds(),
                    variant.modelId(),
                    containedWaterSprite,
                    waterBlock instanceof AnthophorosBlock ? geometry.planterSurface(textureGetter) : null
            );
            return bakedModel;
        }
    }

    private record ResolvedMaterials(
            List<TextureAtlasSprite> sprites,
            List<Identifier> textureIds,
            List<Boolean> worldPhaseMaterials
    ) {
        private ResolvedMaterials {
            sprites = List.copyOf(sprites);
            textureIds = List.copyOf(textureIds);
            worldPhaseMaterials = List.copyOf(worldPhaseMaterials);
        }
    }

}
