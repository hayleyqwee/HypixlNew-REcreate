package net.swofty.type.skyblockgeneric.data.datapoints;

import net.swofty.commons.protocol.JacksonSerializer;
import net.swofty.type.skyblockgeneric.data.SkyBlockDatapoint;

import java.util.Set;

public class DatapointCatacombs extends SkyBlockDatapoint<DatapointCatacombs.Progress> {
    private static final JacksonSerializer<Progress> SERIALIZER = new JacksonSerializer<>(Progress.class);

    public DatapointCatacombs(String key) {
        super(key, new Progress(0, Set.of()), SERIALIZER);
    }

    public record Progress(int level, Set<Integer> completedFloors, String selectedClass) {
        public Progress {
            completedFloors = completedFloors == null ? Set.of() : Set.copyOf(completedFloors);
        }

        public Progress(int level, Set<Integer> completedFloors) {
            this(level, completedFloors, null);
        }

        public Progress withSelectedClass(String selectedClass) {
            return new Progress(level, completedFloors, selectedClass);
        }
    }
}
