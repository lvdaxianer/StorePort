package cc.lvdaxianerplus.storeport.provider.localfs;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.StorageProvider;
import cc.lvdaxianerplus.storeport.testing.StorageProviderContract;
import cc.lvdaxianerplus.storeport.testing.StorageProviderContractContext;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.io.TempDir;

class LocalFsContractTest extends StorageProviderContract {

    @TempDir
    Path tempDir;

    @Override
    protected StorageProviderContractContext context() {
        StorageProfile validProfile = StorageProfile.builder()
            .profileId("local-valid")
            .providerType("localfs")
            .bucket("assets")
            .properties(Map.of("rootDir", tempDir.toString()))
            .build();

        StorageProfile invalidProfile = StorageProfile.builder()
            .profileId("local-invalid")
            .providerType("localfs")
            .bucket("assets")
            .properties(Map.of())
            .build();

        return new StorageProviderContractContext() {
            @Override
            public StorageProvider provider() {
                return new LocalFileSystemStorageProvider();
            }

            @Override
            public StorageProfile validProfile() {
                return validProfile;
            }

            @Override
            public StorageProfile invalidProfile() {
                return invalidProfile;
            }

            @Override
            public String keyPrefix() {
                return "contract";
            }
        };
    }
}
