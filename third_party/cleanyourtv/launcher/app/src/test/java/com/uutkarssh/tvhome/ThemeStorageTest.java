package com.uutkarssh.tvhome;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * The two places a theme file can be (RFC-THEME-1 on this fork): the launcher's own private copy
 * the provider writes (no firmware can lock the app out of its own files dir) and the external
 * folder the shell's plain copy writes. A read prefers the private copy; the collection falls back
 * to the external folder only when the private one holds no image.
 */
public class ThemeStorageTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void thePrivateCopyDecidesWhenItIsThere() throws IOException {
        File own = file("own/config.json");
        File external = file("external/config.json");
        assertEquals(own, Config.pickThemeFile(own, external));
    }

    @Test
    public void theExternalCopyIsTheAnswerOnlyWithoutThePrivateOne() throws IOException {
        File external = file("external/config.json");
        assertEquals(external, Config.pickThemeFile(new File("own/config.json"), external));
    }

    @Test
    public void aMissingFileAnswersTheExternalPathOrNull() throws IOException {
        File external = file("external/config.json");
        assertEquals(external, Config.pickThemeFile(new File("own/config.json"), external));
        assertNull(Config.pickThemeFile(new File("own/config.json"), null));
        assertNull(Config.pickThemeFile(null, null));
    }

    @Test
    public void theCollectionFallsBackToTheExternalFolderWhenThePrivateOneIsEmpty() throws IOException {
        File ownDir = dir("own/wallpapers");       // exists, no images
        File externalDir = dir("external/wallpapers");
        image(externalDir, "01-dusk.jpg");
        image(externalDir, "02-night.jpg");
        List<File> images = Config.mergeCollections(ownDir, externalDir);
        assertEquals(Arrays.asList("01-dusk.jpg", "02-night.jpg"), names(images));
    }

    @Test
    public void thePrivateCollectionWinsWhenItHasImages() throws IOException {
        File ownDir = dir("own/wallpapers");
        image(ownDir, "own.jpg");
        File externalDir = dir("external/wallpapers");
        image(externalDir, "external.jpg");
        List<File> images = Config.mergeCollections(ownDir, externalDir);
        assertEquals(Arrays.asList("own.jpg"), names(images));
    }

    @Test
    public void aMissingFolderIsNoImagesAndNoCrash() throws IOException {
        assertTrue(Config.mergeCollections(new File("no/such/dir"), null).isEmpty());
        assertTrue(Config.mergeCollections(null, new File("no/such/dir")).isEmpty());
    }

    private List<String> names(List<File> files) {
        return files.stream().map(File::getName).sorted().collect(java.util.stream.Collectors.toList());
    }

    private File file(String path) throws IOException {
        File f = tmp.newFolder();
        // newFolder() once per call, so the parent exists and the file sits in it
        File file = new File(f, path.substring(path.lastIndexOf('/') + 1));
        write(file);
        return file;
    }

    private File dir(String path) throws IOException {
        File parent = tmp.newFolder();
        File dir = new File(parent, path.substring(path.lastIndexOf('/') + 1));
        assertTrue(dir.mkdir());
        return dir;
    }

    private void image(File dir, String name) throws IOException {
        write(new File(dir, name));
    }

    private void write(File file) throws IOException {
        assertTrue(file.createNewFile());
        try (java.io.FileOutputStream out = new java.io.FileOutputStream(file)) {
            out.write('x');   // WallpaperRotation.images skips an empty file
        }
    }
}
