/*
 * Copyright (c) 2024 Osiris-Team.
 * All rights reserved.
 *
 * This software is copyrighted work, licensed under the terms
 * of the MIT-License. Consult the "LICENSE" file for details.
 */

package com.osiris.autoplug.client.tasks.updater.mods;

import com.osiris.autoplug.client.configs.UpdaterConfig;
import com.osiris.autoplug.client.utils.GD;
import com.osiris.autoplug.client.utils.SteamCMD;
import com.osiris.betterthread.BThreadManager;
import com.osiris.jlib.logger.AL;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskModsUpdaterSteamWorkshopTest {

    @Test
    void updatesSteamWorkshopModThroughNormalModsUpdaterFlow() throws Exception {
        String originalUserDir = System.getProperty("user.dir");
        File originalWorkingDir = GD.WORKING_DIR;
        File originalDownloadsDir = GD.DOWNLOADS_DIR;
        File tempDir = new File("target/steam-workshop-flow-test-" + System.nanoTime());
        File workDir = new File(tempDir, "server");
        File logFile = new File(workDir, "logs/latest.log");
        logFile.getParentFile().mkdirs();
        workDir.mkdirs();
        try {
            System.setProperty("user.dir", workDir.getAbsolutePath());
            GD.WORKING_DIR = workDir;
            GD.DOWNLOADS_DIR = new File(workDir, "autoplug/downloads");
            GD.DOWNLOADS_DIR.mkdirs();
            new AL().start("AL", true, logFile, false, false);

            File modDir = new File(workDir, "mods/@CF");
            modDir.mkdirs();
            Files.write(new File(modDir, "old.txt").toPath(), "old".getBytes(StandardCharsets.UTF_8));
            Files.write(new File(modDir, "meta.cpp").toPath(), (
                    "protocol = 1;\n" +
                            "publishedid = 1559212036;\n" +
                            "name = \"CF\";\n" +
                            "timestamp = 100;\n").getBytes(StandardCharsets.UTF_8));

            UpdaterConfig updaterConfig = new UpdaterConfig();
            updaterConfig.mods_updater.setValues("true");
            updaterConfig.mods_updater_profile.setValues("AUTOMATIC");
            updaterConfig.mods_updater_path.setValues("./mods");
            updaterConfig.mods_updater_async.setValues("false");
            updaterConfig.server_software.setValues("221100");
            updaterConfig.save();

            FakeSteamCMD steamCMD = new FakeSteamCMD(tempDir, "200");
            TestTaskModsUpdater updater = new TestTaskModsUpdater(new BThreadManager(), steamCMD);
            updater.runAtStart();

            assertEquals(1, steamCMD.detailsCalls);
            assertEquals(1, steamCMD.downloadCalls);
            assertTrue(new File(modDir, "updated.txt").exists());

            String modsYml = new String(Files.readAllBytes(new File(workDir, "autoplug/mods.yml").toPath()), StandardCharsets.UTF_8);
            assertTrue(modsYml.contains("steam-workshop-id"));
            assertTrue(modsYml.contains("1559212036"));
            assertTrue(modsYml.contains("200"));
        } finally {
            System.setProperty("user.dir", originalUserDir);
            GD.WORKING_DIR = originalWorkingDir;
            GD.DOWNLOADS_DIR = originalDownloadsDir;
        }
    }

    private static class TestTaskModsUpdater extends TaskModsUpdater {
        private final SteamCMD steamCMD;

        private TestTaskModsUpdater(BThreadManager manager, SteamCMD steamCMD) {
            super("ModsUpdater", manager);
            this.steamCMD = steamCMD;
        }

        @Override
        SteamCMD createSteamCMD() {
            return steamCMD;
        }
    }

    private static class FakeSteamCMD extends SteamCMD {
        private final String timeUpdated;
        private int detailsCalls;
        private int downloadCalls;

        private FakeSteamCMD(File root, String timeUpdated) {
            this.timeUpdated = timeUpdated;
            this.destDir = new File(root, "steamcmd");
        }

        @Override
        public SteamWorkshopItemDetails getWorkshopItemDetails(String workshopItemId) {
            detailsCalls++;
            return new SteamWorkshopItemDetails(workshopItemId, "CF", timeUpdated, null);
        }

        @Override
        public boolean installOrUpdateWorkshopItem(String workshopAppId, String workshopItemId, Consumer<String> onLog, Consumer<String> onLogErr) {
            downloadCalls++;
            try {
                File downloaded = getWorkshopItemDir(workshopAppId, workshopItemId);
                downloaded.mkdirs();
                Files.write(new File(downloaded, "updated.txt").toPath(), "updated".getBytes(StandardCharsets.UTF_8));
                onLog.accept("Success. Downloaded item " + workshopItemId);
                return true;
            } catch (Exception e) {
                onLogErr.accept(e.getMessage());
                return false;
            }
        }
    }
}
