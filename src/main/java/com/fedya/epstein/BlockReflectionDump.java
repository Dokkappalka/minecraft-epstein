package com.fedya.epstein;

import net.minecraft.block.AbstractBlock;
import java.lang.reflect.Method;

public class BlockReflectionDump {
    public static void main(String[] args) {
        try {
            Class<?> settingsClass = AbstractBlock.Settings.class;
            System.out.println("AbstractBlock.Settings methods:");
            for (Method m : settingsClass.getDeclaredMethods()) {
                System.out.println(" - " + m.getName() + " taking " + (m.getParameterTypes().length > 0 ? java.util.Arrays.toString(m.getParameterTypes()) : "0 args"));
            }
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }
}
