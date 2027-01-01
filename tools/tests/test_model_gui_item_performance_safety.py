from __future__ import annotations

import unittest

from daedalon_test_support import JAVA_ROOT, REPO_ROOT, RESOURCES, load_json


class GuiItemPerformanceSafetyTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        obj_root = JAVA_ROOT / "client/model/obj"
        cls.baked = (obj_root / "ObjMeshBakedModel.java").read_text(
            encoding="utf-8"
        )
        cls.template = (obj_root / "ObjGuiIconTemplate.java").read_text(
            encoding="utf-8"
        )
        cls.rasterizer = (obj_root / "ObjGuiRasterizer.java").read_text(
            encoding="utf-8"
        )
        cls.queue = (obj_root / "ObjGuiIconWorkQueue.java").read_text(encoding="utf-8")
        cls.plugin = (obj_root / "ObjMeshModelLoadingPlugin.java").read_text(
            encoding="utf-8"
        )
        cls.item = cls.baked[cls.baked.index("public ItemModel itemModel()") :
                             cls.baked.index("public void collectParts(")]

    def test_gui_cache_is_narrow_and_unavailable_icons_use_world_mesh(self) -> None:
        # 26.4.1 manages the icon atlas. The mod provides a stable identity and
        # an item mesh, without installing the old immediate-mode GUI hook.
        mixins = load_json(RESOURCES / "daedalon.mixins.json")["client"]
        self.assertNotIn("client.ItemRendererMixin", mixins)
        self.assertIn("state.appendModelIdentityElement(this)", self.item)
        self.assertIn("layer.setParticleMaterial(particleMaterial())", self.item)
        self.assertIn("layer.setItemTransform(metadataModel.getTransform(display))", self.item)
        self.assertIn("layer.setUsesBlockLight(true)", self.item)
        self.assertIn("(itemMesh == null ? mesh : itemMesh).outputTo(output)", self.item)
        self.assertIn("output.pushTransform(textureTransform)", self.item)
        self.assertRegex(self.item, r"finally\s*\{\s*output.popTransform\(\)")
        self.assertNotIn("ObjGuiIconCache", self.plugin + self.baked)

    def test_axiom_preview_reuses_baked_obj_geometry_and_item_transform(self) -> None:
        preview = self.baked[self.baked.index("ObjGuiIconTemplate createAxiomPreviewTemplate(") :
                             self.baked.index("List<Identifier> materialTextureIds()")]
        self.assertIn("lanternParts==null?mesh:lanternParts.iconMesh()", preview)
        self.assertIn("lanternParts.previewMesh(assembly,suspension,", preview)
        self.assertIn("metadataModel.getTransform(ItemDisplayContext.GUI)", preview)
        self.assertIn("ObjGuiIconTemplate.create(preview,", preview)
        self.assertIn("count[0], 256", preview)

    def test_axiom_fallback_never_intercepts_or_blocks_native_item_rendering(self) -> None:
        mixins = load_json(RESOURCES / "daedalon.mixins.json")["client"]
        self.assertFalse(any(name.startswith("client.axiom.") for name in mixins))
        for work in ("createAxiomPreviewTemplate(", "generateCell(", "renderIcon(",
                     "new NativeImage", ".upload(", ".join(", "rasterize("):
            self.assertNotIn(work, self.item)
        self.assertIn("context.modifyItemModelAfterBake().register", self.plugin)
        self.assertIn("model == null ? original :", self.plugin)

    def test_each_family_template_rasterizes_every_baked_quad(self) -> None:
        self.assertIn("mesh.forEach(quad ->", self.template)
        self.assertIn("ProjectionBounds.measure", self.template)
        self.assertIn("FRAME_FILL = 14.0F / 16.0F", self.template)
        self.assertIn("sampleResolution * FRAME_FILL", self.template)
        self.assertNotIn("guiTransformation.scale.x() / 0.6F", self.plugin)
        self.assertIn("visitedQuads[0] != expectedQuadCount", self.template)
        self.assertIn("int sourceQuadCount()", self.template)
        self.assertIn(
            "ShaderTerrainNormalBridge.decodeObjMaterialTag(quad.tag())",
            self.template,
        )
        self.assertIn("rasterizer.rasterize(a, b, c, materialTag)", self.template)
        self.assertIn("rasterizer.rasterize(a, c, d, materialTag)", self.template)
        self.assertIn("preview.forEach(q->count[0]++)", self.baked)
        self.assertNotIn("ObjGuiIconTemplate.create(", self.plugin)
        self.assertIn("Float.NEGATIVE_INFINITY", self.rasterizer)
        self.assertIn("candidateDepth <= depth[index]", self.rasterizer)

    def test_shared_geometry_releases_parsed_obj_data_after_baking(self) -> None:
        shared_geometry = self.plugin[
            self.plugin.index("private static final class SharedGeometry") :
            self.plugin.index("private static final class PreparedModel")
        ]
        bake_method = shared_geometry[
            shared_geometry.index("private synchronized ObjMeshBakedModel.GeometryBakeResult bake(") :
            shared_geometry.index("private synchronized PlanterContentsSurface planterSurface(")
        ]

        self.assertIn("private ObjMeshData data;", shared_geometry)
        self.assertNotIn("private final ObjMeshData data;", shared_geometry)
        self.assertIn(
            "private final Map<String, Identifier> materialTextures;",
            shared_geometry,
        )
        self.assertIn("this.materialTextures = data.materialTextures();", shared_geometry)
        self.assertIn("ObjMeshData sourceData = Objects.requireNonNull(", bake_method)
        self.assertIn(
            "baked = ObjMeshBakedModel.bakeGeometry(definition, sourceData, worldTexturePhase);",
            bake_method,
        )
        self.assertIn("data = null;", bake_method)
        self.assertLess(
            bake_method.index("baked = ObjMeshBakedModel.bakeGeometry("),
            bake_method.index("data = null;"),
        )
        self.assertNotIn(
            "data.", bake_method[bake_method.index("data = null;") :]
        )
        self.assertIn(
            "return textureId == null ? materialTextures.get(materialName) : textureId;",
            shared_geometry,
        )

    def test_normal_mesh_diagnostics_do_not_pollute_player_logs(self) -> None:
        self.assertIn(
            'Daedalon.LOGGER.debug(\n'
            '                        "[Daedalon OBJ Mesh] prepared',
            self.plugin,
        )
        diagnostics = self.plugin[
            self.plugin.index("String mtl =") :
            self.plugin.index("return baked;", self.plugin.index("String mtl ="))
        ]
        self.assertIn("shared geometry cache MISS", diagnostics)
        self.assertIn("extends outside one block", diagnostics)
        self.assertEqual(2, diagnostics.count("Daedalon.LOGGER.debug("))
        self.assertNotIn("Daedalon.LOGGER.info(", diagnostics)
        self.assertNotIn("Daedalon.LOGGER.warn(", diagnostics)

    def test_native_item_mesh_is_shared_per_family_and_bounded_per_reload(self) -> None:
        self.assertIn("if (baked != null) return baked;", self.plugin)
        self.assertIn("if (itemData != null)", self.plugin)
        self.assertIn("itemMesh = itemBake.mesh();", self.plugin)
        self.assertIn("itemData = null;", self.plugin)
        self.assertIn("!itemBake.materialNames().equals(baked.materialNames())", self.plugin)
        self.assertNotIn("new NativeImage(", self.plugin + self.item)
        self.assertNotIn("new Framebuffer(", self.plugin + self.item)

    def test_visible_requests_are_lazy_and_worker_upload_memory_is_bounded(self) -> None:
        # The native item path must never submit CPU raster/upload requests.
        for expensive in ("readTexture(", "sourceTexture(", "renderIcon(", "atlasPage(", ".upload(", "bakeGeometry("):
            self.assertNotIn(expensive, self.item)
        self.assertIn("pending.size() >= capacity", self.queue)
        self.assertIn("request.generation() == generation", self.queue)
        self.assertIn("close(result.value())", self.queue)
        self.assertIn("close(value)", self.queue)

    def test_icons_use_vanilla_lighting_and_display_transforms_are_complete(self) -> None:
        display_generator = REPO_ROOT / "tools/generate_obj_display_models.py"
        self.assertTrue(display_generator.is_file())
        self.assertIn("LIGHT_POWER = 0.6F", self.rasterizer)
        self.assertIn("AMBIENT_LIGHT = 0.4F", self.rasterizer)
        self.assertIn("KEY_LIGHT_X = 0.2F", self.rasterizer)
        self.assertIn("FILL_LIGHT_X = -0.2F", self.rasterizer)
        self.assertIn("layer.setUsesBlockLight(true)", self.item)
        self.assertIn("metadataModel.getTransform(display)", self.item)

        display_root = RESOURCES / "assets/daedalon/models/block/mesh"
        contexts = {
            "thirdperson_righthand", "thirdperson_lefthand",
            "firstperson_righthand", "firstperson_lefthand",
            "ground", "gui", "fixed",
        }
        for path in display_root.glob("*_display.json"):
            display = load_json(path)["display"]
            self.assertEqual(contexts, set(display), path.name)
            if path.name == "corbel_display.json":
                self.assertEqual(10, display["gui"]["rotation"][1])
                self.assertEqual(0.125, display["thirdperson_righthand"]["scale"][0])
                self.assertEqual(0.13, display["firstperson_righthand"]["scale"][0])
            elif path.name.startswith("urn_") or path.name == "capital_display.json":
                self.assertEqual([20, 190, 0], display["gui"]["rotation"])
            elif path.name in {"plinth_display.json", "finial_display.json", "decor_display.json",
                               "monument_display.json", "fountain_basin_display.json", "fountain_bowl_display.json"}:
                self.assertEqual([30, 225, 0], display["gui"]["rotation"])
            elif path.name in {"hedra_display.json", "exedra_display.json", "anthophoros_display.json",
                               "monopteros_display.json"}:
                self.assertEqual([30, 45, 0], display["gui"]["rotation"])
            elif path.name.endswith(("_frieze_display.json", "_panel_display.json")):
                self.assertEqual([15, 10, 0], display["gui"]["rotation"])
            elif path.name == "krene_display.json":
                self.assertEqual(10, display["gui"]["rotation"][1])
            if path.name in {"finial_display.json", "plinth_display.json"}:
                self.assertEqual(0.1875, display["thirdperson_righthand"]["scale"][0])
                self.assertEqual(0.2, display["firstperson_righthand"]["scale"][0])

    def test_active_pack_textures_and_reload_cleanup_are_mandatory(self) -> None:
        self.assertIn("PreparableModelLoadingPlugin.register(", self.plugin)
        self.assertIn("load(family, shared.resourceManager(), executor)", self.plugin)
        self.assertIn("baker.materials().get(material, display).sprite()", self.plugin)
        self.assertIn("new Material(variant.textureId()", self.plugin)
        self.assertIn("new Material(variant.particleTextureId()", self.plugin)
        index = self.plugin[self.plugin.index("private static void initialize("):]
        self.assertIn("Map<Identifier, PreparedModel> items = new LinkedHashMap<>()", index)
        self.assertIn("items.get(info.itemId())", index)
        self.assertNotIn("static final Map<Identifier, PreparedModel>", self.plugin)


if __name__ == "__main__":
    unittest.main()
