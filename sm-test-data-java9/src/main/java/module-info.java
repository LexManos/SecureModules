/*
 * Copyright (c) Forge Development LLC
 * SPDX-License-Identifier: LGPL-2.1-only
 */

import net.minecraftforge.securemodules.api.Automatic;

@Automatic
module test {
    exports test;

    requires static cpw.mods.securejarhandler;
}