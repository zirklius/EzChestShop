package net.alex9849.arm.events;

import net.alex9849.arm.regions.Region;

public class RestoreRegionEvent extends RegionEvent {

    public RestoreRegionEvent(Region region) {
        super(region);
    }
}
