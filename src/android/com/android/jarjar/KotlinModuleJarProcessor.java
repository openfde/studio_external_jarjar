package com.android.jarjar;

import com.tonicsystems.jarjar.util.EntryStruct;
import com.tonicsystems.jarjar.util.JarProcessor;
import kotlinx.metadata.internal.metadata.jvm.deserialization.ModuleMapping;
import kotlinx.metadata.jvm.KmModule;
import kotlinx.metadata.jvm.KmPackageParts;
import kotlinx.metadata.jvm.KotlinModuleMetadata;
import org.objectweb.asm.commons.Remapper;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * JarProcessor that applies a provided Remapper to *.kotlin_module files.
 */
public class KotlinModuleJarProcessor implements JarProcessor {
    private final Remapper remapper;

    public KotlinModuleJarProcessor(Remapper pr) {
        remapper = pr;
    }

    @Override
    public boolean process(EntryStruct struct) throws IOException {
        if (struct.name.endsWith(".kotlin_module")) {
            KotlinModuleMetadata kmm = KotlinModuleMetadata.read(struct.data);
            KmModule km = kmm.toKmModule();
            Map<String, KmPackageParts> newParts = new HashMap<>();
            km.getPackageParts().forEach((key, value) -> {
                String newKey = (String)remapper.mapValue(key);
                List<String> fileFacades = value.getFileFacades();
                List<String> newFF = fileFacades.stream().map(it -> (String)remapper.mapValue(it)).toList();
                fileFacades.clear();
                fileFacades.addAll(newFF);
                Map<String, String> newMFCP = new HashMap<>();
                Map<String, String> multiFileClassParts = value.getMultiFileClassParts();
                multiFileClassParts.forEach((k, v) ->
                        newMFCP.put((String)remapper.mapValue(k), (String)remapper.mapValue(v)));
                multiFileClassParts.clear();
                multiFileClassParts.putAll(newMFCP);
                newParts.put(newKey, value);
            });
            km.getPackageParts().clear();
            km.getPackageParts().putAll(newParts);
            int[] version = ModuleMapping.Companion.readVersionNumber(
                    new DataInputStream(new ByteArrayInputStream(struct.data)));
            kmm = KotlinModuleMetadata.Companion.write(km, version);
            struct.data = kmm.getBytes();
        }
        return true;
    }
}
