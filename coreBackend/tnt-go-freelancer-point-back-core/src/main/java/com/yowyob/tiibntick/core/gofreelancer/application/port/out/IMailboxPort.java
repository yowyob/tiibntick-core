package com.yowyob.tiibntick.core.gofreelancer.application.port.out;

import reactor.core.publisher.Mono;

/**
 * Where the person making the current request reads their mail: the Kernel account's recovery address when it
 * has one, else the account address (which on the platform's accounts is often a login alias such as
 * {@code user@yowyob.com} with no mailbox). Empty when it cannot be read; the Kernel gives no way to read
 * another person's address, so only the caller's own mailbox is available.
 */
public interface IMailboxPort {

    Mono<String> currentMailbox();

    /** The caller's mailbox and phone (either may be {@code null}); empty when the account cannot be read. */
    default Mono<String[]> currentContact() {
        return currentMailbox().map(m -> new String[] {m, null});
    }
}
