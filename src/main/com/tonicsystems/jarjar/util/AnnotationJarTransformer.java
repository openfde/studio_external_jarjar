/*
 * Copyright (C) 2020 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.tonicsystems.jarjar.util;

import com.tonicsystems.jarjar.PackageRemapper;

import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

public class AnnotationJarTransformer extends JarTransformer {
    private final PackageRemapper pr;

    public AnnotationJarTransformer(PackageRemapper pr) {
        this.pr = pr;
    }

    protected ClassVisitor transform(ClassVisitor v) {
        CV cv = new CV();
        cv.setTarget(v);
        return cv;
    }

    final class CV extends ClassVisitor {

        String className;

        boolean renamed;

         CV() {
            super(Opcodes.ASM6);
        }

        @Override
        public void visit(int version,
                int access,
                String name,
                String signature,
                String superName,
                String[] interfaces) {
             className = name;
            String na = pr.map(className);
            renamed = na != null && !na.equals(name);
             super.visit(version, access, name, signature, superName, interfaces);
        }

        @Override
        public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
            if (descriptor.contains("UnsupportedAppUsage")) {
                if (renamed) {
                    System.err.println("SATAYEV " + className + " " +pr.map(className));
                    return null;
                }
            }
            return super.visitAnnotation(descriptor, visible);
        }

        @Override
        public FieldVisitor visitField(int access, String name, String descriptor, String signature,
                Object value) {
            FieldVisitor fva = super.visitField(access, name, descriptor, signature, value);
            return new FieldVisitor(Opcodes.ASM6, fva) {
                @Override
                public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                    if (descriptor.contains("UnsupportedAppUsage")) {
                        if (renamed) {
                            System.err.println("SATAYEV2 " + className + " " +pr.map(className));
                            return null;
                        }
                    }
                    return super.visitAnnotation(descriptor, visible);
                }
            };
        }

        @Override
        public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
            return new MethodVisitor(Opcodes.ASM6, super.visitMethod(access, name, desc, signature, exceptions)) {
                @Override
                public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                    if (descriptor.contains("UnsupportedAppUsage")) {
                        if (renamed) {
                            System.err.println("SATAYEV3 " + className + " " +pr.map(className));
                            return null;
                        }
                    }
                    return super.visitAnnotation(descriptor, visible);
                }
            };
        }

        public void setTarget(ClassVisitor cv) {
            this.cv = cv;
        }
    }
}
