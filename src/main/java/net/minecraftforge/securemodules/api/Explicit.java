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
 * Instructs SecureModules to do no processing of your module-info.class
 * This will prevent your module from being converted to an Open module.
 * This will prevent your module from having its packages verified or fixed.
 *
 * Use with caution, may cause issues if your module is not accessible to other libraries.
 */
@Retention(RUNTIME)
@Target(MODULE)
public @interface Explicit {
}
