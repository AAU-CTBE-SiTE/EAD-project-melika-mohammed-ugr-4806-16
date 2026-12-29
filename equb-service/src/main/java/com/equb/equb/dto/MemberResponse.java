package com.equb.equb.dto;

import com.equb.equb.entity.Membership;

public record MemberResponse(Long userId, String username) {

    public static MemberResponse from(Membership membership) {
        return new MemberResponse(membership.getUserId(), membership.getUsername());
    }
}
