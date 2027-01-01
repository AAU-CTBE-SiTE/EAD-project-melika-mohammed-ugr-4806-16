package com.equb.equb.repository;

// One row of a grouped query: how many rows belong to this equb.
public record EqubCount(Long equbId, long count) {
}
