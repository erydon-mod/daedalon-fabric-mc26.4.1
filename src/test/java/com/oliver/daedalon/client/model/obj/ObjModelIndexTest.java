package com.oliver.daedalon.client.model.obj;

import com.oliver.daedalon.client.model.obj.ObjMeshModelLoadingPlugin.PreparedModels;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.*;

final class ObjModelIndexTest {
    @Test
    void reloadPublishesAllFamiliesInRegistrationOrderAndForgetsRemovedModels() {
        var first = new CompletableFuture<List<String>>();
        var last = CompletableFuture.completedFuture(List.of("urn"));
        var loading = PreparedModels.collect(List.of(first, last));
        assertFalse(loading.isDone());
        first.complete(List.of("plinth", "plinth_aged"));
        var original = loading.join();
        assertEquals(List.of("plinth", "plinth_aged", "urn"), original);
        assertThrows(UnsupportedOperationException.class, original::clear);
        assertEquals(List.of("urn"), PreparedModels.collect(List.of(last)).join());
    }

    @Test
    void failedFamilyPreventsPublishingAPartialReload() {
        var failure = new IllegalStateException("Missing OBJ");
        var loading = PreparedModels.collect(List.of(
                CompletableFuture.completedFuture(List.of("urn")),
                CompletableFuture.failedFuture(failure)));
        assertSame(failure, assertThrows(CompletionException.class, loading::join).getCause());
    }
}
