package com.jiance.business.storage;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.StandardEnvironment;
import static org.junit.jupiter.api.Assertions.*;

class ImageStorageTest {
    @Test
    void avatarPathsWorkForBothStorageModes() {
        var file=UUID.randomUUID()+".png";
        assertTrue(ImageStorage.isMemberAvatar("/profile/avatar/"+file));
        assertTrue(ImageStorage.isMemberAvatar("/profile/eos/avatar/"+file));
        assertFalse(ImageStorage.isMemberAvatar("/profile/eos/upload/"+file));
        assertFalse(ImageStorage.isMemberAvatar("/profile/eos/avatar/other/"+file));
        assertFalse(ImageStorage.isMemberAvatar("/profile/eos/avatar/"+file+".html"));
    }

    @Test
    void incompleteCloudSettingsDoNotSilentlySwitchToDisk() {
        var env = new StandardEnvironment();
        env.getPropertySources().remove("systemProperties");
        env.getPropertySources().remove("systemEnvironment");
        env.getPropertySources().addFirst(new org.springframework.core.env.MapPropertySource(
            "test", java.util.Map.of("jiance.eos.enabled","true")));
        assertThrows(IllegalStateException.class, () -> new ImageStorage(env));
    }
}
