import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class WordSlot {
    public final int startRow;
    public final int startCol;
    public final int length;
    public final boolean isHorizontal;
    public final Point[] cells;
    private List<String> candidates;

    public WordSlot(int startRow, int startCol, int length, boolean isHorizontal) {
        this.startRow = startRow;
        this.startCol = startCol;
        this.length = length;
        this.isHorizontal = isHorizontal;
        this.cells = new Point[length];
        this.candidates = new ArrayList<>();

        for (int i = 0; i < length; i++) {
            if (isHorizontal) {
                cells[i] = new Point(startCol + i, startRow);
            } else {
                cells[i] = new Point(startCol, startRow + i);
            }
        }
    }

    public Point getCell(int position) {
        return cells[position];
    }

    public int positionOf(int row, int col) {
        for (int i = 0; i < cells.length; i++) {
            if (cells[i].y == row && cells[i].x == col) {
                return i;
            }
        }
        return -1;
    }

    public void initCandidates(Trie trie) {
        Word emptyPrefix = new Word("", length);
        List<String> allWords = trie.findWordsWithPrefix(emptyPrefix);
        candidates = new ArrayList<>(allWords);
    }

    public boolean filterCandidates(Character[][] grid) {
        int before = candidates.size();
        candidates.removeIf(word -> {
            for (int i = 0; i < length; i++) {
                Character cell = grid[cells[i].y][cells[i].x];
                Set<java.lang.Character> domain = cell.getDomain();
                if (!domain.contains(word.charAt(i))) {
                    return true;
                }
            }
            return false;
        });
        return candidates.size() < before;
    }

    public Set<java.lang.Character> getValidCharsAtPosition(int pos) {
        Set<java.lang.Character> valid = new HashSet<>();
        for (String word : candidates) {
            valid.add(word.charAt(pos));
        }
        return valid;
    }

    public int candidateCount() {
        return candidates.size();
    }

    public List<String> getCandidates() {
        return candidates;
    }

    public void setCandidates(List<String> candidates) {
        this.candidates = new ArrayList<>(candidates);
    }

    @Override
    public String toString() {
        String dir = isHorizontal ? "H" : "V";
        return dir + "(" + startRow + "," + startCol + " len=" + length + " cands=" + candidates.size() + ")";
    }
}
