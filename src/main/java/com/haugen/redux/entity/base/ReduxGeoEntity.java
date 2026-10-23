package com.haugen.redux.entity.base;

import software.bernie.geckolib.animatable.GeoEntity;

public interface ReduxGeoEntity extends GeoEntity {

    @Override
    default double getBoneResetTime() {
        return 5;
    }
}
