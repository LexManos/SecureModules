/*
 * Copyright (c) Forge Development LLC
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package net.minecraftforge.securemodules.api;

import static java.lang.annotation.ElementType.MODULE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

/**
 * Convert this module info to an automatic module.
 * This is effectivly the same as specifying Automatic-Module-Name in your MANIFEST.MF
 * However, this will read the provides, mainClass, version, and packages from the module-info.class
 * Bypassing the need to walk your archive's file tree. Speeding up loading.
 */
@Retention(RUNTIME)
@Target(MODULE)
public @interface Automatic {
}
