package pro.kaleert.stt;

import com.github.kwhat.jnativehook.GlobalScreen;
import com.github.kwhat.jnativehook.NativeHookException;
import com.github.kwhat.jnativehook.NativeInputEvent;
import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;
import com.github.kwhat.jnativehook.keyboard.NativeKeyListener;

import java.util.HashSet;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class GlobalHotkeyManager implements AutoCloseable, NativeKeyListener {
    private final HotkeySpec hotkeySpec;
    private final Runnable toggleAction;
    private final Runnable stopAction;
    private final Runnable cancelAction;
    private final Set<Integer> pressed = new HashSet<>();
    private boolean fired;

    public GlobalHotkeyManager(String hotkey, Runnable toggleAction, Runnable stopAction, Runnable cancelAction) {
        this.hotkeySpec = HotkeySpec.parse(hotkey);
        this.toggleAction = toggleAction;
        this.stopAction = stopAction;
        this.cancelAction = cancelAction;
    }

    public void start() throws NativeHookException {
        Logger logger = Logger.getLogger(GlobalScreen.class.getPackage().getName());
        logger.setLevel(Level.OFF);
        logger.setUseParentHandlers(false);
        if (!GlobalScreen.isNativeHookRegistered()) {
            GlobalScreen.registerNativeHook();
        }
        GlobalScreen.addNativeKeyListener(this);
    }

    @Override
    public void close() {
        GlobalScreen.removeNativeKeyListener(this);
        if (GlobalScreen.isNativeHookRegistered()) {
            try {
                GlobalScreen.unregisterNativeHook();
            } catch (NativeHookException ignored) {
            }
        }
    }

    @Override
    public void nativeKeyPressed(NativeKeyEvent event) {
        if (!pressed.add(event.getKeyCode())) {
            return;
        }
        if (event.getKeyCode() == NativeKeyEvent.VC_ESCAPE) {
            cancelAction.run();
            return;
        }
        if (event.getKeyCode() == NativeKeyEvent.VC_ENTER) {
            stopAction.run();
            return;
        }
        if (fired || !matchesPrimaryKey(event.getKeyCode())) {
            return;
        }
        for (String modifier : hotkeySpec.modifiers()) {
            if (!isModifierPressed(modifier, event.getModifiers())) {
                return;
            }
        }
        fired = true;
        toggleAction.run();
    }

    @Override
    public void nativeKeyReleased(NativeKeyEvent event) {
        pressed.remove(event.getKeyCode());
        if (matchesPrimaryKey(event.getKeyCode())) {
            fired = false;
        }
    }

    @Override
    public void nativeKeyTyped(NativeKeyEvent nativeEvent) {
    }

    private boolean matchesPrimaryKey(int keyCode) {
        String key = hotkeySpec.key();
        return switch (key) {
            case "space" -> keyCode == NativeKeyEvent.VC_SPACE;
            case "Return" -> keyCode == NativeKeyEvent.VC_ENTER;
            case "Escape" -> keyCode == NativeKeyEvent.VC_ESCAPE;
            default -> switch (key.toUpperCase()) {
                case "A" -> keyCode == NativeKeyEvent.VC_A;
                case "B" -> keyCode == NativeKeyEvent.VC_B;
                case "C" -> keyCode == NativeKeyEvent.VC_C;
                case "D" -> keyCode == NativeKeyEvent.VC_D;
                case "E" -> keyCode == NativeKeyEvent.VC_E;
                case "F" -> keyCode == NativeKeyEvent.VC_F;
                case "G" -> keyCode == NativeKeyEvent.VC_G;
                case "H" -> keyCode == NativeKeyEvent.VC_H;
                case "I" -> keyCode == NativeKeyEvent.VC_I;
                case "J" -> keyCode == NativeKeyEvent.VC_J;
                case "K" -> keyCode == NativeKeyEvent.VC_K;
                case "L" -> keyCode == NativeKeyEvent.VC_L;
                case "M" -> keyCode == NativeKeyEvent.VC_M;
                case "N" -> keyCode == NativeKeyEvent.VC_N;
                case "O" -> keyCode == NativeKeyEvent.VC_O;
                case "P" -> keyCode == NativeKeyEvent.VC_P;
                case "Q" -> keyCode == NativeKeyEvent.VC_Q;
                case "R" -> keyCode == NativeKeyEvent.VC_R;
                case "S" -> keyCode == NativeKeyEvent.VC_S;
                case "T" -> keyCode == NativeKeyEvent.VC_T;
                case "U" -> keyCode == NativeKeyEvent.VC_U;
                case "V" -> keyCode == NativeKeyEvent.VC_V;
                case "W" -> keyCode == NativeKeyEvent.VC_W;
                case "X" -> keyCode == NativeKeyEvent.VC_X;
                case "Y" -> keyCode == NativeKeyEvent.VC_Y;
                case "Z" -> keyCode == NativeKeyEvent.VC_Z;
                case "0" -> keyCode == NativeKeyEvent.VC_0;
                case "1" -> keyCode == NativeKeyEvent.VC_1;
                case "2" -> keyCode == NativeKeyEvent.VC_2;
                case "3" -> keyCode == NativeKeyEvent.VC_3;
                case "4" -> keyCode == NativeKeyEvent.VC_4;
                case "5" -> keyCode == NativeKeyEvent.VC_5;
                case "6" -> keyCode == NativeKeyEvent.VC_6;
                case "7" -> keyCode == NativeKeyEvent.VC_7;
                case "8" -> keyCode == NativeKeyEvent.VC_8;
                case "9" -> keyCode == NativeKeyEvent.VC_9;
                default -> false;
            };
        };
    }

    private boolean isModifierPressed(String modifier, int modifiers) {
        return switch (modifier) {
            case "Control" -> (modifiers & NativeInputEvent.CTRL_MASK) != 0;
            case "Alt" -> (modifiers & NativeInputEvent.ALT_MASK) != 0;
            case "Shift" -> (modifiers & NativeInputEvent.SHIFT_MASK) != 0;
            case "Meta" -> (modifiers & NativeInputEvent.META_MASK) != 0;
            default -> false;
        };
    }
}
