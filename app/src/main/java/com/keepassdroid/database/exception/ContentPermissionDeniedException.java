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
package com.keepassdroid.database.exception;

import android.net.Uri;

import java.io.FileNotFoundException;

/**
 * The content provider refused access to a URI, e.g. because the persisted URI permission was
 * never taken or was revoked after the document was replaced.
 */
public class ContentPermissionDeniedException extends FileNotFoundException {
    private final Uri uri;

    public ContentPermissionDeniedException(Uri uri) {
        super();
        this.uri = uri;
    }

    public Uri getUri() {
        return uri;
    }
}
