package com.equb.equb.dto;

import java.util.List;

// One equb together with its members, in the order they joined.
public record EqubDetailResponse(EqubResponse equb, List<MemberResponse> members) {
}
