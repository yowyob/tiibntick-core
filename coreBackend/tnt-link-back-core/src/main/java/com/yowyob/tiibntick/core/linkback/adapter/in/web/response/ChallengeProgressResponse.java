package com.yowyob.tiibntick.core.linkback.adapter.in.web.response;

import com.yowyob.tiibntick.core.linkback.application.port.in.ManageReputationUseCase.Progress;

public record ChallengeProgressResponse(ChallengeResponse challenge, long done, int target, boolean completed) {

    public static ChallengeProgressResponse of(Progress p) {
        return new ChallengeProgressResponse(ChallengeResponse.of(p.challenge()), p.done(), p.challenge().getTarget(), p.completed());
    }
}
