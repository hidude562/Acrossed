import java.util.*;

public class CSPSolver {
    private Character[][] grid;
    private Trie trie;
    private List<WordSlot> wordSlots;
    private Map<Long, List<WordSlot>> cellToSlots; // key = row * 1000 + col
    private int gridSize;
    private int backtracks = 0;
    private int assignments = 0;

    public CSPSolver(Character[][] grid, TrieDictionary dictionary, int size) {
        this.grid = grid;
        this.trie = dictionary.trie;
        this.gridSize = size;
        this.wordSlots = new ArrayList<>();
        this.cellToSlots = new HashMap<>();

        extractWordSlots();
        buildCellToSlotMap();
    }

    private long cellKey(int row, int col) {
        return (long) row * 1000 + col;
    }

    private void extractWordSlots() {
        // Horizontal slots
        for (int row = 0; row < gridSize; row++) {
            int startCol = -1;
            for (int col = 0; col <= gridSize; col++) {
                boolean blocked = (col == gridSize) || grid[row][col].getIsBlocked();
                if (blocked) {
                    if (startCol >= 0) {
                        int len = col - startCol;
                        if (len >= 2) {
                            wordSlots.add(new WordSlot(row, startCol, len, true));
                        }
                        startCol = -1;
                    }
                } else {
                    if (startCol < 0) {
                        startCol = col;
                    }
                }
            }
        }

        // Vertical slots
        for (int col = 0; col < gridSize; col++) {
            int startRow = -1;
            for (int row = 0; row <= gridSize; row++) {
                boolean blocked = (row == gridSize) || grid[row][col].getIsBlocked();
                if (blocked) {
                    if (startRow >= 0) {
                        int len = row - startRow;
                        if (len >= 2) {
                            wordSlots.add(new WordSlot(startRow, col, len, false));
                        }
                        startRow = -1;
                    }
                } else {
                    if (startRow < 0) {
                        startRow = row;
                    }
                }
            }
        }
    }

    private void buildCellToSlotMap() {
        for (WordSlot slot : wordSlots) {
            for (Point cell : slot.cells) {
                long key = cellKey(cell.y, cell.x);
                cellToSlots.computeIfAbsent(key, k -> new ArrayList<>()).add(slot);
            }
        }
    }

    private void initializeAllDomains() {
        for (int row = 0; row < gridSize; row++) {
            for (int col = 0; col < gridSize; col++) {
                grid[row][col].initializeDomain();
            }
        }
    }

    private void initializeAllCandidates() {
        for (WordSlot slot : wordSlots) {
            slot.initCandidates(trie);
        }
    }

    // Trail-based undo record: tracks domain and candidate changes for one backtrack level
    private static class TrailRecord {
        // Domains that were changed: (row, col) -> previous domain
        final Map<Long, Set<java.lang.Character>> domainChanges = new HashMap<>();
        // Candidate lists that were changed: slot index -> previous candidates
        final Map<Integer, List<String>> candidateChanges = new HashMap<>();
        // The cell that was assigned
        final Point assignedCell;

        TrailRecord(Point assignedCell) {
            this.assignedCell = assignedCell;
        }

        void saveDomain(long key, Set<java.lang.Character> domain) {
            // Only save the first time (the state before any changes at this level)
            if (!domainChanges.containsKey(key)) {
                domainChanges.put(key, new HashSet<>(domain));
            }
        }

        void saveCandidates(int slotIndex, List<String> candidates) {
            if (!candidateChanges.containsKey(slotIndex)) {
                candidateChanges.put(slotIndex, new ArrayList<>(candidates));
            }
        }
    }

    // Current trail for recording changes during propagation
    private TrailRecord currentTrail;

    // AC-3 propagation starting from slots containing the given cell.
    // If startCell is null, propagate from all slots (initial pass).
    private boolean ac3Propagate(Point startCell) {
        Queue<WordSlot> queue = new LinkedList<>();

        if (startCell == null) {
            queue.addAll(wordSlots);
        } else {
            List<WordSlot> slots = cellToSlots.get(cellKey(startCell.y, startCell.x));
            if (slots != null) {
                queue.addAll(slots);
            }
        }

        Set<WordSlot> inQueue = new HashSet<>(queue);

        while (!queue.isEmpty()) {
            WordSlot slot = queue.poll();
            inQueue.remove(slot);

            // Save candidates before filtering (if trail is active)
            int slotIndex = wordSlots.indexOf(slot);
            if (currentTrail != null) {
                currentTrail.saveCandidates(slotIndex, slot.getCandidates());
            }

            // Filter candidates by current domains
            slot.filterCandidates(grid);

            if (slot.candidateCount() == 0) {
                return false; // Inconsistency
            }

            // Update domains for each cell in this slot
            for (int i = 0; i < slot.length; i++) {
                Point cell = slot.getCell(i);
                Character gridCell = grid[cell.y][cell.x];

                if (gridCell.isAssigned()) continue;

                Set<java.lang.Character> validChars = slot.getValidCharsAtPosition(i);
                Set<java.lang.Character> currentDomain = gridCell.getDomain();

                // Intersect current domain with valid chars from this slot
                Set<java.lang.Character> newDomain = new HashSet<>(currentDomain);
                newDomain.retainAll(validChars);

                if (newDomain.isEmpty()) {
                    return false; // Dead end
                }

                if (newDomain.size() < currentDomain.size()) {
                    // Record the change before modifying
                    if (currentTrail != null) {
                        currentTrail.saveDomain(cellKey(cell.y, cell.x), currentDomain);
                    }
                    gridCell.setDomain(newDomain);

                    // Enqueue other slots containing this cell
                    List<WordSlot> otherSlots = cellToSlots.get(cellKey(cell.y, cell.x));
                    if (otherSlots != null) {
                        for (WordSlot otherSlot : otherSlots) {
                            if (otherSlot != slot && !inQueue.contains(otherSlot)) {
                                queue.add(otherSlot);
                                inQueue.add(otherSlot);
                            }
                        }
                    }
                }
            }
        }

        return true;
    }

    private void restoreTrail(TrailRecord trail) {
        // Restore domains
        for (Map.Entry<Long, Set<java.lang.Character>> entry : trail.domainChanges.entrySet()) {
            long key = entry.getKey();
            int row = (int) (key / 1000);
            int col = (int) (key % 1000);
            grid[row][col].setDomain(entry.getValue());
        }

        // Restore candidate lists
        for (Map.Entry<Integer, List<String>> entry : trail.candidateChanges.entrySet()) {
            wordSlots.get(entry.getKey()).setCandidates(entry.getValue());
        }

        // Unassign the cell
        if (trail.assignedCell != null) {
            grid[trail.assignedCell.y][trail.assignedCell.x].unassign();
        }
    }

    // Select the unassigned cell with the smallest domain (MRV heuristic)
    private Point selectUnassignedVariable() {
        Point best = null;
        int bestDomainSize = Integer.MAX_VALUE;
        int bestSlotCandidates = Integer.MAX_VALUE;

        for (int row = 0; row < gridSize; row++) {
            for (int col = 0; col < gridSize; col++) {
                Character cell = grid[row][col];
                if (cell.getIsBlocked() || cell.isAssigned()) continue;

                int ds = cell.domainSize();
                if (ds < bestDomainSize) {
                    bestDomainSize = ds;
                    best = new Point(col, row);
                    bestSlotCandidates = getTotalSlotCandidates(row, col);
                } else if (ds == bestDomainSize) {
                    int totalCands = getTotalSlotCandidates(row, col);
                    if (totalCands < bestSlotCandidates) {
                        best = new Point(col, row);
                        bestSlotCandidates = totalCands;
                    }
                }
            }
        }

        return best;
    }

    private int getTotalSlotCandidates(int row, int col) {
        int total = 0;
        List<WordSlot> slots = cellToSlots.get(cellKey(row, col));
        if (slots != null) {
            for (WordSlot slot : slots) {
                total += slot.candidateCount();
            }
        }
        return total;
    }

    // Order domain values by LCV: prefer values that leave more candidates in crossing slots
    private List<java.lang.Character> orderDomainValues(Point cell) {
        Set<java.lang.Character> domain = grid[cell.y][cell.x].getDomain();
        List<WordSlot> slots = cellToSlots.get(cellKey(cell.y, cell.x));

        if (slots == null || slots.isEmpty()) {
            return new ArrayList<>(domain);
        }

        // Pre-compute counts per value per slot to avoid N^2 scanning in comparator
        Map<java.lang.Character, Integer> scores = new HashMap<>();
        for (char c : domain) scores.put(c, 0);

        for (WordSlot slot : slots) {
            int pos = slot.positionOf(cell.y, cell.x);
            for (String word : slot.getCandidates()) {
                char ch = word.charAt(pos);
                if (scores.containsKey(ch)) {
                    scores.put(ch, scores.get(ch) + 1);
                }
            }
        }

        List<java.lang.Character> values = new ArrayList<>(domain);
        values.sort((a, b) -> Integer.compare(scores.get(b), scores.get(a)));
        return values;
    }

    private boolean backtrackingSearch() {
        Point cell = selectUnassignedVariable();
        if (cell == null) {
            return true; // All cells assigned
        }

        List<java.lang.Character> values = orderDomainValues(cell);

        for (char value : values) {
            assignments++;

            // Start a new trail for this assignment
            TrailRecord trail = new TrailRecord(cell);
            currentTrail = trail;

            // Save domain before assignment
            trail.saveDomain(cellKey(cell.y, cell.x), grid[cell.y][cell.x].getDomain());
            grid[cell.y][cell.x].assign(value);

            if (ac3Propagate(cell)) {
                if (backtrackingSearch()) {
                    return true;
                }
            }

            backtracks++;
            currentTrail = null;
            restoreTrail(trail);
        }

        return false;
    }

    public boolean solve() {
        System.out.println("CSP Solver: " + wordSlots.size() + " word slots extracted");

        initializeAllDomains();
        initializeAllCandidates();

        System.out.println("Candidates loaded. Running initial AC-3...");

        // Initial AC-3 pass from all slots (no trail needed)
        currentTrail = null;
        if (!ac3Propagate(null)) {
            System.out.println("Initial AC-3 found inconsistency - no solution exists for this grid.");
            return false;
        }

        System.out.println("After initial AC-3:");
        for (WordSlot slot : wordSlots) {
            System.out.println("  " + slot);
        }
        printDomainSizes();

        System.out.println("Starting backtracking search...");
        boolean result = backtrackingSearch();

        System.out.println("Assignments: " + assignments + ", Backtracks: " + backtracks);
        return result;
    }

    private void printDomainSizes() {
        System.out.print("Domain sizes:\n");
        for (int row = 0; row < gridSize; row++) {
            for (int col = 0; col < gridSize; col++) {
                if (grid[row][col].getIsBlocked()) {
                    System.out.print(" #  ");
                } else {
                    System.out.printf("%2d  ", grid[row][col].domainSize());
                }
            }
            System.out.println();
        }
    }
}
