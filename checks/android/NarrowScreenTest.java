package cn.cellfloat.monitor;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=36,qualifiers="en-rUS-w320dp-h640dp-port-mdpi")
public class NarrowScreenTest {
    @Test public void narrow() throws Exception {
        RuntimeEnvironment.setFontScale(1.4f);
        new ScreenTest().tabs("small",false,false);
    }
}
