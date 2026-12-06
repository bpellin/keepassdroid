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
package com.keepassdroid;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.annotation.IdRes;
import androidx.annotation.StringRes;

import com.android.keepass.R;
import com.keepassdroid.utils.Util;

public final class SupportMenu {
    private SupportMenu() {
    }

    public static void bind(Context context, Menu menu) {
        bindLink(context, menu, R.id.menu_donate, R.string.donate_url);
        bindLink(context, menu, R.id.menu_patreon, R.string.patreon_url);
    }

    private static void bindLink(Context context, Menu menu, @IdRes int itemId, @StringRes int urlId) {
        MenuItem item = menu.findItem(itemId);
        if (item == null) {
            return;
        }

        item.setOnMenuItemClickListener(clicked -> {
            try {
                Util.gotoUrl(context, urlId);
                return true;
            } catch (ActivityNotFoundException e) {
                Toast.makeText(context, R.string.error_failed_to_launch_link, Toast.LENGTH_LONG).show();
                return false;
            }
        });
    }
}
