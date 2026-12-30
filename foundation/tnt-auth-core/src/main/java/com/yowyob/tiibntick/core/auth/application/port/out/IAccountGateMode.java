package com.yowyob.tiibntick.core.auth.application.port.out;

import com.yowyob.tiibntick.core.auth.config.TntUserGateProperties;

/**
 * The mode of the person gate chosen by a platform administrator at run time (D-313). {@link #current()} is read on
 * every request, so an implementation answers from memory and refreshes itself in the background; it never blocks and
 * never throws. {@code null} means "no choice made": the deployment property {@code tnt.user.gate.mode} applies.
 */
public interface IAccountGateMode {

    TntUserGateProperties.Mode current();
}
