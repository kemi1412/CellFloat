package cn.cellfloat.monitor;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=36,qualifiers="zh-rCN-w800dp-h360dp-land-mdpi")
public class WideScreenTest {
    @Test public void landscape() throws Exception { new ScreenTest().tabs("wide",false,true); }
}
