package openccjavawasm;

import java.io.InputStream;
import org.teavm.backend.javascript.TeaVMJavaScriptHost;
import org.teavm.jso.JSObject;
import org.teavm.model.ClassHolder;
import org.teavm.model.MethodDescriptor;
import org.teavm.model.MethodReference;
import org.teavm.model.Program;
import org.teavm.model.ValueType;
import org.teavm.model.instructions.ExitInstruction;
import org.teavm.model.instructions.InvocationType;
import org.teavm.model.instructions.InvokeInstruction;
import org.teavm.model.optimization.UnreachableBasicBlockEliminator;
import org.teavm.vm.spi.TeaVMHost;
import org.teavm.vm.spi.TeaVMPlugin;

/** Reuses TeaVM's generated resource lookup and replaces its eager JS decoding at compile time. */
public final class EmbeddedResourceCompatibility implements TeaVMPlugin {
    private static final MethodDescriptor GET_RESOURCE =
            new MethodDescriptor("getResourceAsStream", String.class, InputStream.class);
    private static final MethodReference LOOKUP_STRING =
            new MethodReference(ClassLoader.class, "resourceToString", JSObject.class, String.class);
    private static final MethodReference EAGER_DECODE =
            new MethodReference("org.teavm.classlib.impl.Base64Impl", "decode",
                    ValueType.parse(byte[].class), ValueType.parse(byte[].class));
    private static final MethodReference OPEN_STREAM =
            new MethodReference(EmbeddedResourceStream.class, "open", String.class, InputStream.class);

    @Override
    public void install(TeaVMHost host) {
        // Wasm GC already opens its binary resource segment without Base64 or a full-size copy.
        if (host.getExtension(TeaVMJavaScriptHost.class) != null) {
            host.add((cls, context) -> {
                if (cls.getName().equals(ClassLoader.class.getName())) replaceEagerDecode(cls);
            });
        }
    }

    private static void replaceEagerDecode(ClassHolder cls) {
        var method = cls.getMethod(GET_RESOURCE);
        Program program = method == null ? null : method.getProgram();
        InvokeInstruction lookup = null;
        boolean eagerDecode = false;
        if (program != null) {
            for (var block : program.getBasicBlocks()) {
                for (var instruction : block) {
                    if (!(instruction instanceof InvokeInstruction call)) continue;
                    if (call.getMethod().equals(LOOKUP_STRING) && call.getReceiver() != null) {
                        if (lookup != null) throw unsupportedLoader();
                        lookup = call;
                    }
                    if (call.getMethod().equals(EAGER_DECODE)) eagerDecode = true;
                }
            }
        }
        if (lookup == null || !eagerDecode) throw unsupportedLoader();

        var block = lookup.getBasicBlock();
        block.detachSuccessors();
        while (lookup.getNext() != null) lookup.getNext().delete();

        var open = new InvokeInstruction();
        open.setType(InvocationType.SPECIAL);
        open.setMethod(OPEN_STREAM);
        open.setArguments(lookup.getReceiver());
        open.setReceiver(program.createVariable());
        block.add(open);

        var exit = new ExitInstruction();
        exit.setValueToReturn(open.getReceiver());
        block.add(exit);
        new UnreachableBasicBlockEliminator().optimize(program, GET_RESOURCE.parameterCount());
    }

    private static IllegalStateException unsupportedLoader() {
        return new IllegalStateException("TeaVM's JavaScript ClassLoader resource lookup changed");
    }
}
