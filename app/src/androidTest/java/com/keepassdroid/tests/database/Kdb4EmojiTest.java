/*
 * Copyright 2026 Brian Pellin.
 *
 * This file is part of KeePassDroid.
 *
 *  KeePassDroid is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 2 of the License, or
 *  (at your option) any later version.
 *
 *  KeePassDroid is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with KeePassDroid.  If not, see <http://www.gnu.org/licenses/>.
 *
 */
package com.keepassdroid.tests.database;

import android.content.Context;

import androidx.test.platform.app.InstrumentationRegistry;

import com.keepassdroid.database.PwDatabaseV4;
import com.keepassdroid.database.PwEntryV4;
import com.keepassdroid.database.PwGroupV4;
import com.keepassdroid.database.load.ImporterV4;
import com.keepassdroid.database.save.PwDbOutput;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

import static org.junit.Assert.assertEquals;

public class Kdb4EmojiTest {
    private PwEntryV4 saveAndReload(PwEntryV4 entry) throws Exception {
        Context ctx = InstrumentationRegistry.getInstrumentation().getTargetContext();
        PwDatabaseV4 db;
        try (InputStream is = ctx.getAssets().open("test-kdbxv4.kdbx")) {
            db = new ImporterV4(ctx.getFilesDir()).openDatabase(is, "1", null);
        }
        db.addEntryTo(entry, db.rootGroup);

        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        PwDbOutput.getInstance(db, bos).output();
        db = new ImporterV4(ctx.getFilesDir())
                .openDatabase(new ByteArrayInputStream(bos.toByteArray()), "1", null);
        db.populateGlobals(db.rootGroup);
        return (PwEntryV4) db.entries.get(entry.uuid);
    }

    @Test
    public void testSavingKeepsEmoji() throws Exception {
        PwEntryV4 entry = new PwEntryV4(new PwGroupV4());
        entry.setString("Title", "\uD83C\uDFE6 Bank", false);
        entry.setString("Notes", "\uD842\uDFB7\u91CE\u5BB6 \uDBFF\uDFFF", false);
        entry.setString("PIN \uD83D\uDD11", "1234 \uD83D\uDE00", false);

        PwEntryV4 saved = saveAndReload(entry);
        assertEquals("\uD83C\uDFE6 Bank", saved.getString("Title"));
        assertEquals("\uD842\uDFB7\u91CE\u5BB6 \uDBFF\uDFFF", saved.getString("Notes"));
        assertEquals("1234 \uD83D\uDE00", saved.getString("PIN \uD83D\uDD11"));
    }

    @Test
    public void testSavingDropsCharactersNotAllowedInXml() throws Exception {
        PwEntryV4 entry = new PwEntryV4(new PwGroupV4());
        entry.setString("Title", "a\uD83D", false);
        entry.setString("Notes", "\uDE00b\uD83Dc\u0001\n\uFFFF\uDE00\uD83D", false);

        PwEntryV4 saved = saveAndReload(entry);
        assertEquals("a", saved.getString("Title"));
        assertEquals("bc\n", saved.getString("Notes"));
    }
}
