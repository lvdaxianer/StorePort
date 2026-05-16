package cc.lvdaxianerplus.storeport.router;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.StorageProvider;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidConfigException;
import cc.lvdaxianerplus.storeport.core.exception.StorageProfileNotFoundException;
import cc.lvdaxianerplus.storeport.core.model.DeleteObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ExistsObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.GetObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ObjectMetadata;
import cc.lvdaxianerplus.storeport.core.model.PutObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.PutObjectResult;
import cc.lvdaxianerplus.storeport.core.model.StatObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.StoredObject;
import java.io.ByteArrayInputStream;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RoutingStorageClientTest {

    @Test
    void shouldRouteByProfileId() {
        StorageProfile profile = StorageProfile.builder()
            .profileId("local-dev")
            .providerType("stub")
            .bucket("assets")
            .build();

        RoutingStorageClient client = new RoutingStorageClient(
            new DefaultStorageRouter(Map.of("stub", new StubProvider())),
            profileId -> {
                if ("local-dev".equals(profileId)) {
                    return profile;
                } else {
                    throw new StorageProfileNotFoundException("profile not found: " + profileId);
                }
            }
        );

        PutObjectResult result = client.put("local-dev", new PutObjectRequest(
            "a.txt",
            new ByteArrayInputStream(new byte[] {1}),
            1L,
            "text/plain",
            Map.of(),
            true
        ));

        assertEquals("a.txt", result.objectKey());
    }

    @Test
    void shouldRejectUnknownProviderType() {
        StorageProfile profile = StorageProfile.builder()
            .profileId("broken")
            .providerType("missing")
            .bucket("assets")
            .build();

        RoutingStorageClient client = new RoutingStorageClient(new DefaultStorageRouter(Map.of()), profileId -> profile);

        assertThrows(StorageInvalidConfigException.class, () ->
            client.exists(profile, new ExistsObjectRequest("a.txt"))
        );
    }

    private static final class StubProvider implements StorageProvider {
        @Override
        public String getProviderType() {
            return "stub";
        }

        @Override
        public PutObjectResult put(StorageProfile profile, PutObjectRequest request) {
            return new PutObjectResult(request.objectKey(), null, request.contentLength(), request.contentType());
        }

        @Override
        public StoredObject get(StorageProfile profile, GetObjectRequest request) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void delete(StorageProfile profile, DeleteObjectRequest request) {
        }

        @Override
        public boolean exists(StorageProfile profile, ExistsObjectRequest request) {
            return false;
        }

        @Override
        public ObjectMetadata stat(StorageProfile profile, StatObjectRequest request) {
            throw new UnsupportedOperationException();
        }
    }
}
