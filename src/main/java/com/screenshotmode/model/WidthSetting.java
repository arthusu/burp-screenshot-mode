package com.screenshotmode.model;

public sealed interface WidthSetting {

    enum Mode {
        FULL("full"),
        PIXEL("pixel"),
        A4("a4"),
        LETTER("letter");

        private final String id;

        Mode(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }

        public static Mode fromId(String id) {
            for (Mode m : values()) {
                if (m.id.equals(id)) return m;
            }
            return FULL;
        }
    }

    Mode mode();

    /** Pixel width target for FULL/PIXEL/A4/LETTER (-1 for FULL means "unlimited"). */
    default int pixels() {
        return -1;
    }

    record Full() implements WidthSetting {
        @Override
        public Mode mode() {
            return Mode.FULL;
        }
    }

    record Pixel(int value) implements WidthSetting {
        @Override
        public Mode mode() {
            return Mode.PIXEL;
        }

        @Override
        public int pixels() {
            return value;
        }
    }

    record A4() implements WidthSetting {
        @Override
        public Mode mode() {
            return Mode.A4;
        }

        @Override
        public int pixels() {
            return 595;
        }
    }

    record Letter() implements WidthSetting {
        @Override
        public Mode mode() {
            return Mode.LETTER;
        }

        @Override
        public int pixels() {
            return 612;
        }
    }
}
