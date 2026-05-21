package compiler.codegen;

import java.util.*;

// Simple register allocator with 4 x86 registers and LRU (Least Recently Used) spilling
// - allocate(temp): assigns a register to a temp; if all busy, evicts the LRU one
// - free(temp): releases the register back to the pool
// - usageOrder: LinkedList tracking most-recently-used order (front = LRU, back = MRU)
public class RegisterAllocator {
    private static final String[] REGISTERS = {"eax", "ebx", "ecx", "edx"};
    private final Map<String, String> allocation = new LinkedHashMap<>();
    private final Set<String> freeRegisters = new LinkedHashSet<>();
    private final LinkedList<String> usageOrder = new LinkedList<>();

    public RegisterAllocator() {
        reset();
    }

    public void reset() {
        allocation.clear();
        freeRegisters.clear();
        usageOrder.clear();
        Collections.addAll(freeRegisters, REGISTERS);
    }

    public String allocate(String temp) {
        if (allocation.containsKey(temp)) {
            usageOrder.remove(temp);
            usageOrder.addLast(temp);
            return allocation.get(temp);
        }
        String reg;
        if (!freeRegisters.isEmpty()) {
            reg = freeRegisters.iterator().next();
            freeRegisters.remove(reg);
        } else {
            // Spill least recently used
            String lru = usageOrder.removeFirst();
            reg = allocation.remove(lru);
        }
        allocation.put(temp, reg);
        usageOrder.addLast(temp);
        return reg;
    }

    public void free(String temp) {
        String reg = allocation.remove(temp);
        if (reg != null) {
            freeRegisters.add(reg);
            usageOrder.remove(temp);
        }
    }

    public boolean isAllocated(String temp) {
        return allocation.containsKey(temp);
    }
}
