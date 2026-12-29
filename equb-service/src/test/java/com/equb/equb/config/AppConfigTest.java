package com.equb.equb.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.equb.equb.entity.Membership;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

class AppConfigTest {

    // With 50 members, the chance that a real shuffle keeps the same order is practically zero.
    @Test
    void shuffleChangesTheOrderAndKeepsEveryMember() {
        List<Membership> joined = LongStream.rangeClosed(1, 50)
                .mapToObj(userId -> new Membership(null, userId, "user" + userId))
                .toList();
        List<Membership> shuffled = new ArrayList<>(joined);

        new AppConfig().memberShuffler().shuffle(shuffled);

        assertThat(shuffled).containsExactlyInAnyOrderElementsOf(joined).isNotEqualTo(joined);
    }
}
