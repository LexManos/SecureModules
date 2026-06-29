/*
 * Copyright (c) Forge Development LLC
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package cpw.mods.jarhandling.impl;

import cpw.mods.jarhandling.JarMetadata;
import net.minecraftforge.securemodules.api.Automatic;
import net.minecraftforge.securemodules.api.Explicit;

import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ModuleVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.module.ModuleDescriptor;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

public class ModuleJarMetadata implements JarMetadata {
    private static final String AUTOMATIC = Type.getDescriptor(Automatic.class);
    private static final String EXPLICIT = Type.getDescriptor(Explicit.class);

    private final ModuleDescriptor descriptor;

    @Deprecated(forRemoval = true, since = "2.3")
    public ModuleJarMetadata(final URI uri, final Set<String> packages) {
        this(uri, () -> packages);
    }

    public ModuleJarMetadata(final URI uri, final Supplier<Set<String>> packages) {
        var mcv = new ModuleClassVisitor();
        var data = read(uri);

        ClassReader cr = new ClassReader(data);
        cr.accept(mcv, 0);

        // Explicit, re-parse using Java's parser so we provide exactly what they want
        if (mcv.annotations.contains(EXPLICIT)) {
            this.descriptor = ModuleDescriptor.read(ByteBuffer.wrap(data));
        // Automatic, use the automatic builder, but don't verify packages, bypassing the need to compute the package list
        } else if (mcv.annotations.contains(AUTOMATIC)) {
            mcv.mfv.auto.packages(mcv.mfv.packages);
            this.descriptor = mcv.mfv.auto.build();
        // Compute seen packages, this makes sure all classes in the jar can be loaded
        } else {
            mcv.mfv.packages.addAll(packages.get());
            mcv.mfv.open.packages(mcv.mfv.packages);
            this.descriptor = mcv.mfv.open.build();
        }
    }

    private static final byte[] read(final URI uri) {
        try {
            return Files.readAllBytes(Path.of(uri));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private class ModuleClassVisitor extends ClassVisitor {
        private Set<String> annotations = new HashSet<>();
        private ModFileVisitor mfv;

        ModuleClassVisitor() {
            super(Opcodes.ASM9);
        }

        @Override
        public AnnotationVisitor visitAnnotation(final String descriptor, final boolean visible) {
            this.annotations.add(descriptor);
            return null;
        }

        @Override
        public ModuleVisitor visitModule(final String name, final int access, final String version) {
            this.mfv = new ModFileVisitor(name, access, version);
            return this.mfv;
        }
    }

    private class ModFileVisitor extends ModuleVisitor {
        private final ModuleDescriptor.Builder open;
        private final ModuleDescriptor.Builder auto;
        private final Set<String> packages = new HashSet<>();

        public ModFileVisitor(final String name, final int access, final String version) {
            super(Opcodes.ASM9);
            open = ModuleDescriptor.newOpenModule(name);
            auto = ModuleDescriptor.newAutomaticModule(name);
            if (version != null) {
                open.version(version);
                auto.version(version);
            }
        }

        @Override
        public void visitExport(final String packaze, final int access, final String... modules) {
            if (modules != null)
                open.exports(packaze.replace('/', '.'), Set.of(modules));
            else
                open.exports(packaze.replace('/', '.'));
        }

        @Override
        public void visitMainClass(final String mainClassRaw) {
            final String mainClass = mainClassRaw.replace('/', '.');
            open.mainClass(mainClass);
            auto.mainClass(mainClass);
        }

        @Override
        public void visitOpen(final String packaze, final int access, final String... modules) {
        }

        @Override
        public void visitPackage(final String packaze) {
            packages.add(packaze.replace('/', '.'));
        }

        @Override
        public void visitProvide(final String serviceRaw, final String... providersRaw) {
            final var service = serviceRaw.replace('/', '.');
            final var providers = new ArrayList<String>(providersRaw.length);
            for (int x = 0; x < providersRaw.length; x++)
                providers.add(providersRaw[x].replace('/', '.'));
            open.provides(service, providers);
            auto.provides(service, providers);
        }

        @Override
        public void visitRequire(final String module, final int access, final String version) {
            Set<ModuleDescriptor.Requires.Modifier> mods;
            if (access == 0)
                mods = Set.of();
            else {
                mods = new HashSet<>();
                if ((access & Opcodes.ACC_TRANSITIVE) != 0)
                    mods.add(ModuleDescriptor.Requires.Modifier.TRANSITIVE);
                if ((access & Opcodes.ACC_STATIC_PHASE) != 0)
                    mods.add(ModuleDescriptor.Requires.Modifier.STATIC);
                if ((access & Opcodes.ACC_SYNTHETIC) != 0)
                    mods.add(ModuleDescriptor.Requires.Modifier.SYNTHETIC);
                if ((access & Opcodes.ACC_MANDATED) != 0)
                    mods.add(ModuleDescriptor.Requires.Modifier.MANDATED);
            }
            if (version != null)
                open.requires(mods, module, ModuleDescriptor.Version.parse(version));
            else
                open.requires(mods, module);
        }

        @Override
        public void visitUse(final String service) {
            open.uses(service.replace('/','.'));
        }
    }

    @Override
    public String name() {
        return descriptor.name();
    }

    @Override
    public String version() {
        return descriptor.version().toString();
    }

    @Override
    public ModuleDescriptor descriptor() {
        return descriptor;
    }
}
