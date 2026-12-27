// SPDX-License-Identifier: Apache-2.0
package io.papermc.paper.configuration;

/**
 * Paper's settings of the whole server ({@code GlobalConfiguration.get()}) as far as plugins read
 * them, with Paper's defaults: bot plugins ask whether players push each other.
 */
public class GlobalConfiguration extends ConfigurationPart {
    private static final GlobalConfiguration INSTANCE = new GlobalConfiguration();

    public Collisions collisions = new Collisions();

    public static GlobalConfiguration get() {
        return INSTANCE;
    }

    /** Paper's {@code collisions} section. */
    public class Collisions extends ConfigurationPart {
        public boolean enablePlayerCollisions = true;
    }
}
