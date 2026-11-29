
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

import itumulator.world.Location;
import itumulator.world.NonBlocking;
import itumulator.world.World;

/**
 * Indlæser en input-fil og bygger verdenen ud fra den. Filformatet er:
 *
 * <pre>
 * N
 * type antal
 * type min-max
 * ...
 * </pre>
 *
 * N er verdenens størrelse. Efter typen står enten et præcist antal eller et interval (min-max),
 * hvor et tilfældigt antal i intervallet tilføjes. Kendte typer: rabbit, grass, burrow, wolf.
 * Tomme linjer ignoreres.
 *
 * Indlæsningen sker i to trin, fordi størrelsen skal kendes, før World/Program kan oprettes:
 * {@link #load(Path)} / {@link #parse(List)} læser filen, og {@link #populate(World, Random)}
 * placerer elementerne tilfældigt i en verden af den rigtige størrelse.
 */
public class SimulationSetup {

    /** En linje i filen: en type og et interval for antallet (min == max for et præcist antal). */
    public record Entry(String type, int min, int max) {
    }

    private static final Set<String> TYPES = Set.of("rabbit", "grass", "burrow","wolf");

    private final int size;
    private final List<Entry> entries;

    private SimulationSetup(int size, List<Entry> entries) {
        this.size = size;
        this.entries = List.copyOf(entries);
    }

    public int getSize() {
        return size;
    }

    public List<Entry> getEntries() {
        return entries;
    }

    public static SimulationSetup load(Path file) throws IOException {
        return parse(Files.readAllLines(file, StandardCharsets.UTF_8));
    }

    /** @throws IllegalArgumentException med linjenummer, hvis filen er ugyldig. */
    public static SimulationSetup parse(List<String> lines) {
        int size = -1;
        List<Entry> entries = new ArrayList<>();
        int lineNo = 0;

        for (String raw : lines) {
            lineNo++;
            String line = raw.replace("﻿", "").trim(); // fjern evt. BOM og mellemrum
            if (line.isEmpty()) {
                continue;
            }

            if (size < 0) {
                size = parseNumber(line, lineNo);
                if (size <= 0) {
                    throw new IllegalArgumentException("Linje " + lineNo + ": størrelsen skal være positiv.");
                }
                continue;
            }

            String[] parts = line.split("\\s+");
            if (parts.length != 2) {
                throw new IllegalArgumentException(
                        "Linje " + lineNo + ": forventede 'type antal' eller 'type min-max', men fik '" + line + "'.");
            }
            String type = parts[0].toLowerCase(Locale.ROOT);
            if (!TYPES.contains(type)) {
                throw new IllegalArgumentException("Linje " + lineNo + ": ukendt type '" + parts[0] + "'.");
            }

            String[] range = parts[1].split("-", -1);
            int min;
            int max;
            if (range.length == 1) {
                min = max = parseNumber(range[0], lineNo);
            } else if (range.length == 2) {
                min = parseNumber(range[0], lineNo);
                max = parseNumber(range[1], lineNo);
            } else {
                throw new IllegalArgumentException("Linje " + lineNo + ": ugyldigt antal '" + parts[1] + "'.");
            }
            if (min > max) {
                throw new IllegalArgumentException("Linje " + lineNo + ": minimum er større end maksimum.");
            }
            entries.add(new Entry(type, min, max));
        }

        if (size < 0) {
            throw new IllegalArgumentException("Filen er tom: verdenens størrelse mangler på første linje.");
        }
        return new SimulationSetup(size, entries);
    }

    private static int parseNumber(String text, int lineNo) {
        try {
            int n = Integer.parseInt(text.trim());
            if (n < 0) {
                throw new IllegalArgumentException("Linje " + lineNo + ": tallet må ikke være negativt.");
            }
            return n;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Linje " + lineNo + ": '" + text + "' er ikke et helt tal.");
        }
    }

    /**
     * Placerer elementerne fra filen tilfældigt i verdenen. Blokerende elementer (kaniner) placeres på felter
     * uden blokerende element, ikke-blokerende (græs, huller) på felter uden ikke-blokerende element.
     * K2-2a: Alle ulve fra samme linje i filen kommer i samme flok. To linjer med ulve giver to flokke.
     *
     * @throws IllegalStateException hvis der ikke er plads til alle elementerne.
     */
    public void populate(World world, Random r) {
        if (world.getSize() != size) {
            throw new IllegalArgumentException(
                    "Verdenen har størrelse " + world.getSize() + ", men filen kræver " + size + ".");
        }
        for (Entry e : entries) {
            int count = e.min() + r.nextInt(e.max() - e.min() + 1);
            WolfPack pack = e.type().equals("wolf") ? new WolfPack() : null;
            for (int i = 0; i < count; i++) {
                Object o = create(e.type(), r);
                if (o instanceof Wolf wolf) {
                    wolf.joinPack(pack);
                }
                place(world, o, e.type(), r);
            }
        }
    }

    private static Object create(String type, Random r) {
        return switch (type) {
            case "rabbit" -> new Rabbit(r.nextInt(2 * Rabbit.ADULT_AGE), r);
            case "grass" -> new Grass(r);
            case "burrow" -> new Burrow();
            case "wolf" -> new Wolf(Wolf.ADULT_AGE, r); // voksne, så flokken kan formere sig (K2-3a)
            default -> throw new IllegalArgumentException("Ukendt type '" + type + "'.");
        };
    }

    private void place(World world, Object o, String type, Random r) {
        List<Location> candidates = new ArrayList<>();
        for (int x = 0; x < size; x++) {
            for (int y = 0; y < size; y++) {
                Location l = new Location(x, y);
                boolean free = (o instanceof NonBlocking) ? !world.containsNonBlocking(l) : world.isTileEmpty(l);
                if (free) {
                    candidates.add(l);
                }
            }
        }
        if (candidates.isEmpty()) {
            throw new IllegalStateException("Der er ikke plads til flere af typen '" + type + "' i verdenen.");
        }
        world.setTile(candidates.get(r.nextInt(candidates.size())), o);
    }
}
