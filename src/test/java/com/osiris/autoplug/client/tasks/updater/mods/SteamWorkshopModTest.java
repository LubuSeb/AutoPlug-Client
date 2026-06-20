/*
 * Copyright (c) 2024 Osiris-Team.
 * All rights reserved.
 *
 * This software is copyrighted work, licensed under the terms
 * of the MIT-License. Consult the "LICENSE" file for details.
 */

package com.osiris.autoplug.client.tasks.updater.mods;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SteamWorkshopModTest {

    @TempDir
    File tempDir;

    @Test
    void readsPublishedIdNameAndTimestampFromMetaCpp() throws Exception {
        File modDir = new File(tempDir, "@CF");
        modDir.mkdirs();
        Files.write(new File(modDir, "meta.cpp").toPath(), (
                "protocol = 1;\n" +
                        "publishedid = 1559212036;\n" +
                        "name = \"CF\";\n" +
                        "timestamp = 5249804932187309401;\n").getBytes(StandardCharsets.UTF_8));

        List<SteamWorkshopMod> mods = SteamWorkshopMod.findIn(tempDir);

        assertEquals(1, mods.size());
        SteamWorkshopMod mod = mods.get(0);
        assertEquals("CF", mod.getName());
        assertEquals("1559212036", mod.getPublishedId());
        assertEquals("5249804932187309401", mod.getVersion());
        assertEquals(modDir.getAbsolutePath(), mod.installationPath);
    }
}
