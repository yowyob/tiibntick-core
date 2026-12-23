package com.yowyob.tiibntick.core.gofreelancer.domain.exception;

import org.springframework.http.HttpStatus;

/** A refusal on the team of a relay point; the {@code code} is what the screens translate. */
public class RelayTeamException extends CodedStatusException {

    public static final String NO_RELAY_POINT = "NO_RELAY_POINT";
    public static final String RELAY_NOT_READY = "RELAY_NOT_READY";
    public static final String INVALID_ROLE = "INVALID_ROLE";
    public static final String CONTRACT_REQUIRED = "CONTRACT_REQUIRED";
    public static final String USER_NOT_FOUND = "USER_NOT_FOUND";
    public static final String MEMBER_NOT_ELIGIBLE = "MEMBER_NOT_ELIGIBLE";
    public static final String ALREADY_MEMBER = "ALREADY_MEMBER";
    public static final String MEMBER_NOT_FOUND = "MEMBER_NOT_FOUND";
    public static final String TEAM_FORBIDDEN = "TEAM_FORBIDDEN";

    private RelayTeamException(HttpStatus status, String code, String reason) {
        super(status, code, reason, null);
    }

    public static RelayTeamException noRelayPoint() {
        return new RelayTeamException(HttpStatus.NOT_FOUND, NO_RELAY_POINT, "No relay point for this account");
    }

    public static RelayTeamException notReady(String reason) {
        return new RelayTeamException(HttpStatus.CONFLICT, RELAY_NOT_READY, reason);
    }

    public static RelayTeamException invalidRole(String role) {
        return new RelayTeamException(HttpStatus.UNPROCESSABLE_CONTENT, INVALID_ROLE,
                "A team member is a manager, a counter operator or a driver: " + role);
    }

    public static RelayTeamException contractRequired() {
        return new RelayTeamException(HttpStatus.UNPROCESSABLE_CONTENT, CONTRACT_REQUIRED,
                "A driver needs a contract type: PERMANENT or INDEPENDENT");
    }

    public static RelayTeamException userNotFound() {
        return new RelayTeamException(HttpStatus.NOT_FOUND, USER_NOT_FOUND,
                "This account has not used TiiBnTick yet");
    }

    public static RelayTeamException notEligible(String reason) {
        return new RelayTeamException(HttpStatus.UNPROCESSABLE_CONTENT, MEMBER_NOT_ELIGIBLE, reason);
    }

    public static RelayTeamException alreadyMember() {
        return new RelayTeamException(HttpStatus.CONFLICT, ALREADY_MEMBER, "This person already has this role here");
    }

    public static RelayTeamException memberNotFound() {
        return new RelayTeamException(HttpStatus.NOT_FOUND, MEMBER_NOT_FOUND, "Team member not found");
    }

    public static RelayTeamException forbidden(String reason) {
        return new RelayTeamException(HttpStatus.FORBIDDEN, TEAM_FORBIDDEN, reason);
    }
}
