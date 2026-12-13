package com.danilo.client.render;

import com.danilo.client.DaniloClient;
import com.danilo.client.module.Modules;

public class Zoom {
    private static float cur = 1f;

    public static float factor() {
        boolean on = Modules.ZOOM.enabled && DaniloClient.zoomKey != null && DaniloClient.zoomKey.isPressed();
        float target = on ? Modules.ZOOM.f("fator") : 1f;
        cur += (target - cur) * 0.3f;
        if (Math.abs(cur - 1f) < 0.001f) cur = 1f;
        return cur;
    }
}
