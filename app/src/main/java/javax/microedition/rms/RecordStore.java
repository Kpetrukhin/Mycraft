package javax.microedition.rms;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

public class RecordStore {
    private static volatile File rmsDir;

    private final File file;
    private final List<byte[]> records = new ArrayList<>();
    private boolean closed = false;

    private RecordStore(File file) {
        this.file = file;
    }

    public static void init(Context context) {
        File dir = new File(context.getApplicationContext().getFilesDir(), "rms");
        if (!dir.exists()) dir.mkdirs();
        rmsDir = dir;
    }

    private static File fileFor(String name) throws Exception {
        File dir = rmsDir;
        if (dir == null) throw new Exception("RecordStore not initialized");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, sanitize(name));
    }

    private static String sanitize(String name) {
        return name.replace('/', '_').replace('\\', '_');
    }

    public static String[] listRecordStores() {
        File dir = rmsDir;
        if (dir == null || !dir.exists()) return null;
        File[] files = dir.listFiles();
        if (files == null || files.length == 0) return null;
        String[] names = new String[files.length];
        for (int i = 0; i < files.length; i++) {
            names[i] = files[i].getName();
        }
        return names;
    }

    public static RecordStore openRecordStore(String recordStoreName, boolean createIfNecessary) throws Exception {
        File f = fileFor(recordStoreName);
        if (!f.exists() && !createIfNecessary) {
            throw new Exception("RecordStore not found: " + recordStoreName);
        }
        RecordStore rs = new RecordStore(f);
        if (f.exists()) {
            try (DataInputStream dis = new DataInputStream(new FileInputStream(f))) {
                int count = dis.readInt();
                for (int i = 0; i < count; i++) {
                    int len = dis.readInt();
                    byte[] data = new byte[len];
                    dis.readFully(data);
                    rs.records.add(data);
                }
            }
        }
        return rs;
    }

    public static void deleteRecordStore(String recordStoreName) throws Exception {
        File f = fileFor(recordStoreName);
        if (f.exists()) {
            f.delete();
        }
    }

    public int addRecord(byte[] data, int offset, int numBytes) throws Exception {
        if (closed) throw new Exception("RecordStore closed");
        byte[] copy = new byte[numBytes];
        System.arraycopy(data, offset, copy, 0, numBytes);
        records.add(copy);
        persist();
        return records.size();
    }

    public byte[] getRecord(int recordId) throws Exception {
        if (closed) throw new Exception("RecordStore closed");
        int idx = recordId - 1;
        if (idx < 0 || idx >= records.size()) {
            throw new Exception("Invalid recordId: " + recordId);
        }
        byte[] src = records.get(idx);
        byte[] copy = new byte[src.length];
        System.arraycopy(src, 0, copy, 0, src.length);
        return copy;
    }

    public int getNumRecords() throws Exception {
        if (closed) throw new Exception("RecordStore closed");
        return records.size();
    }

    public int getNextRecordID() throws Exception {
        if (closed) throw new Exception("RecordStore closed");
        return records.size() + 1;
    }

    public void setRecord(int recordId, byte[] newData, int offset, int numBytes) throws Exception {
        if (closed) throw new Exception("RecordStore closed");
        int idx = recordId - 1;
        if (idx < 0 || idx >= records.size()) {
            throw new Exception("Invalid recordId: " + recordId);
        }
        byte[] copy = new byte[numBytes];
        System.arraycopy(newData, offset, copy, 0, numBytes);
        records.set(idx, copy);
        persist();
    }

    public void deleteRecord(int recordId) throws Exception {
        if (closed) throw new Exception("RecordStore closed");
        int idx = recordId - 1;
        if (idx < 0 || idx >= records.size()) {
            throw new Exception("Invalid recordId: " + recordId);
        }
        records.remove(idx);
        persist();
    }

    public int getRecordSize(int recordId) throws Exception {
        if (closed) throw new Exception("RecordStore closed");
        int idx = recordId - 1;
        if (idx < 0 || idx >= records.size()) {
            throw new Exception("Invalid recordId: " + recordId);
        }
        return records.get(idx).length;
    }

    public RecordEnumeration enumerateRecords(Object filter, Object comparator, boolean keepUpdated) throws Exception {
        if (closed) throw new Exception("RecordStore closed");
        final int total = records.size();
        return new RecordEnumeration() {
            private int nextId = 1;

            @Override
            public boolean hasNextElement() {
                return nextId <= total;
            }

            @Override
            public int nextRecordId() throws Exception {
                if (nextId > total) throw new Exception("Invalid recordId: " + nextId);
                return nextId++;
            }

            @Override
            public void destroy() {
                nextId = total + 1;
            }
        };
    }

    public int getSizeAvailable() throws Exception {
        if (closed) throw new Exception("RecordStore closed");
        File dir = rmsDir;
        long free = (dir != null) ? dir.getUsableSpace() : 1048576L;
        return free > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) Math.max(0L, free);
    }

    public void closeRecordStore() throws Exception {
        closed = true;
    }

    private void persist() throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (DataOutputStream dos = new DataOutputStream(bos)) {
            dos.writeInt(records.size());
            for (byte[] rec : records) {
                dos.writeInt(rec.length);
                dos.write(rec);
            }
        }
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(bos.toByteArray());
        }
    }
}
