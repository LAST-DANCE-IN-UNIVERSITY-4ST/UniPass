package vn.unipass.logging;

import org.hibernate.Interceptor;
import org.hibernate.type.Type;
import org.springframework.stereotype.Component;

/**
 * While a request is open, records every loaded or written JPA row with its member names.
 * tblSystemLog is skipped so the trace does not record itself.
 */
@Component
public class EntityChangeLogger implements Interceptor {

    @Override
    public boolean onLoad(Object entity, Object id, Object[] state, String[] propertyNames, Type[] types) {
        remember("ĐỌC", entity, id, propertyNames, state, null);
        return false;
    }

    @Override
    public boolean onSave(Object entity, Object id, Object[] state, String[] propertyNames, Type[] types) {
        remember("THÊM", entity, id, propertyNames, state, null);
        return false;
    }

    @Override
    public boolean onFlushDirty(
            Object entity,
            Object id,
            Object[] currentState,
            Object[] previousState,
            String[] propertyNames,
            Type[] types) {
        remember("SỬA", entity, id, propertyNames, currentState, previousState);
        return false;
    }

    @Override
    public void onDelete(Object entity, Object id, Object[] state, String[] propertyNames, Type[] types) {
        remember("XÓA", entity, id, propertyNames, state, null);
    }

    private static void remember(String action, Object entity, Object id, String[] names, Object[] state, Object[] previous) {
        try {
            if (!DebugEntityBuffer.active() || entity == null) {
                return;
            }
            if (entity.getClass().getName().contains("SystemLog")) {
                return;
            }
            DebugEntityBuffer.add(DebugFieldFormat.entityLine(action, entity, id, names, state, previous));
        } catch (RuntimeException ignored) {
            // A debug line must not fail the query that loaded the row.
        }
    }
}
