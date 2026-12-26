package wsm.graalvm;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Runtime top-level bindings plus compile-time declaration knowledge.
 *
 * Lambda locals do not live here; they live in Truffle frames. The declaration
 * set exists only so a sequential top-level define can shadow an ordinary
 * non-Canon registry surface while recursive definitions resolve themselves.
 */
final class GlobalBindings {
    private final Map<String, Object> values = new HashMap<>();
    private final Map<Sid8, Object> valuesById = new HashMap<>();
    private final Map<String, MacroValue> macros = new HashMap<>();
    private final Map<Sid8, MacroValue> macrosById = new HashMap<>();
    private final Set<String> declared = new HashSet<>();

    GlobalBindings() {
        declare("t");
        define("t", Value.symbol("t"));
        // Host bootstrap mechanism, mirroring my-lisp macro_substrate install().
        declare("make-macro");
        define("make-macro", makeMacroHostBinding());
    }

    /** MakeMacro mechanism: language-owned defmacro, host-owned closure materializer. */
    static WsmFunc makeMacroHostBinding() {
        return args -> {
            WsmError.arity(args, 1, "make-macro");
            if (args[0] instanceof WsmFunc closure) return new MacroValue(closure);
            throw new WsmError(
                    WsmError.Kind.TYPE,
                    "make-macro expects an evaluated closure");
        };
    }

    /** Minimal Macro value delegating expansion to the captured closure. */
    public static final class MacroValue
            implements com.oracle.truffle.api.interop.TruffleObject {
        private final WsmFunc expand;
        MacroValue(WsmFunc expand) { this.expand = expand; }
        public Object expand(Object[] syntaxArgs) { return expand.call(syntaxArgs); }
    }

    void declare(String name) {
        declared.add(name);
    }

    boolean isDeclared(String name) {
        return declared.contains(name);
    }

    void define(String name, Object value) {
        declared.add(name);
        values.put(name, value);
    }

    Object lookup(String name) {
        if (!values.containsKey(name)) {
            throw new WsmError(
                    WsmError.Kind.UNKNOWN_SYMBOL,
                    "unbound symbol: " + name);
        }
        return values.get(name);
    }

    /** Bind one live Lisp value to its exact registry identity, without a spelling key. */
    void define(Sid8 id, Object value) {
        Object existing = valuesById.putIfAbsent(id, value);
        if (existing != null && existing != value) {
            throw new WsmError(
                    WsmError.Kind.INVALID_FORM,
                    "semantic identity already bound to a different live value: " + id);
        }
    }

    boolean isBound(Sid8 id) {
        return valuesById.containsKey(id);
    }

    Object lookup(Sid8 id) {
        if (!valuesById.containsKey(id)) {
            throw new WsmError(
                    WsmError.Kind.UNKNOWN_SYMBOL,
                    "unbound semantic identity: " + id);
        }
        return valuesById.get(id);
    }

    void defineMacro(String name, MacroValue macro) {
        declared.add(name);
        macros.put(name, macro);
    }

    void defineMacro(Sid8 id, MacroValue macro) {
        MacroValue existing = macrosById.putIfAbsent(id, macro);
        if (existing != null && existing != macro) {
            throw new WsmError(
                    WsmError.Kind.INVALID_FORM,
                    "macro identity already bound to a different MacroValue: " + id);
        }
    }

    boolean isMacro(Sid8 id) {
        return macrosById.containsKey(id);
    }

    MacroValue macro(Sid8 id) {
        MacroValue macro = macrosById.get(id);
        if (macro == null) {
            throw new WsmError(
                    WsmError.Kind.UNKNOWN_SYMBOL,
                    "unknown macro identity: " + id);
        }
        return macro;
    }

    boolean isMacro(String name) {
        return macros.containsKey(name);
    }

    MacroValue macro(String name) {
        MacroValue macro = macros.get(name);
        if (macro == null) {
            throw new WsmError(
                    WsmError.Kind.UNKNOWN_SYMBOL,
                    "unknown macro: " + name);
        }
        return macro;
    }

}
