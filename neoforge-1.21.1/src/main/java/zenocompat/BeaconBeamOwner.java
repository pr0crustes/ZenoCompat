package zenocompat;

import java.util.List;

/**
 * 26.1's beacon beam owner: a block entity that shows beacon-like beam sections. 1.21.1's beacon renderer only draws
 * beacons, so on 1.21.1 a mod's own renderer has to read the sections.
 */
public interface BeaconBeamOwner {
    List<Section> getBeamSections();

    class Section {
        private final int color;
        private int height;

        public Section(int color) {
            this.color = color;
            this.height = 1;
        }

        public void increaseHeight() {
            height++;
        }

        public int getColor() {
            return color;
        }

        public int getHeight() {
            return height;
        }
    }
}
