package dev.startersdelight.item;

import net.minecraft.world.inventory.tooltip.TooltipComponent;

/** Asks the client to draw a carved pattern inside a tooltip. */
public record PatternTooltip(long pattern) implements TooltipComponent {}
