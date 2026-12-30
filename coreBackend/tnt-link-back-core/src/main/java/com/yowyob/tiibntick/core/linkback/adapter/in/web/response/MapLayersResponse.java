package com.yowyob.tiibntick.core.linkback.adapter.in.web.response;

import java.util.List;

public record MapLayersResponse(List<NetworkNodeResponse> nodes, List<NetworkAlertResponse> alerts,
                                List<NetworkNodeResponse> beacons) {
}
