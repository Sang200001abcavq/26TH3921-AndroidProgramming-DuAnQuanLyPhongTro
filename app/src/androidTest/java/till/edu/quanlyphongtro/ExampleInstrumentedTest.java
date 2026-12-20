package till.edu.quanlyphongtro;

import android.content.Context;

import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

/**
 * Instrumented test, which will execute on an Android device.
 *
 * @see <a href="http://d.android.com/tools/testing">Testing documentation</a>
 */
@RunWith(AndroidJUnit4.class)
public class ExampleInstrumentedTest {
    @Test
    public void useAppContext() {
        // Context of the app under test.
        Context appContext = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertEquals("till.edu.quanlyphongtro", appContext.getPackageName());
    }

    @Test
    public void invoiceCanBeSharedMarkedPaidAndProtectedFromEditing() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase("quan_ly_phong_tro.db");
        TroDatabase database = new TroDatabase(context);
        long roomId = database.addRoom("Test room", 2500000, "");
        long invoiceId = database.addInvoice(roomId, 12, 2026,
                100, 110, 20, 24, 2500000, 3500, 15000, 20000, 50000, 0, 2945000);

        assertTrue(invoiceId > 0);
        assertTrue(database.isLatestUnpaidInvoice(invoiceId));
        assertTrue(database.markInvoicePaid(invoiceId));
        assertFalse(database.updateInvoice(invoiceId, 100, 120, 20, 25, 0, 3000000));
        assertTrue(database.unmarkInvoicePaid(invoiceId));
        assertTrue(database.updateInvoice(invoiceId, 100, 120, 20, 25, 0, 3000000));
        assertTrue(database.deleteInvoice(invoiceId));

        database.close();
        context.deleteDatabase("quan_ly_phong_tro.db");
    }
}
