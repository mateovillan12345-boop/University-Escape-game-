package domain;

/**
 * Life cycle of a power-up:
 *   ON_MAP -> STORED -> ACTIVE   (collectible power-ups)
 *   ON_MAP -> ACTIVE   (instant power-ups)
 */
public enum PowerStatus {
    ON_MAP,
    STORED,
    ACTIVE
}
