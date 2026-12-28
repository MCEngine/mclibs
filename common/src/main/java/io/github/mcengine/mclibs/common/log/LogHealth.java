package io.github.mcengine.mclibs.common.log;

/**
 * How recording goes since the server started.
 *
 * @param recorded  How many entries the plugins recorded.
 * @param stored    How many the database took, with those from the disk.
 * @param inMemory  How many wait in memory.
 * @param onDisk    How many wait on the disk.
 * @param dropped   How many are lost, because there was no room.
 * @param refused   How many the database will never take.
 * @param storedAt  When the database last took some, in milliseconds since 1970; 0 for never.
 * @param lastError What went wrong the last time, or null.
 */
public record LogHealth(long recorded, long stored, int inMemory, int onDisk, long dropped, long refused, long storedAt,
                        String lastError) {
}
