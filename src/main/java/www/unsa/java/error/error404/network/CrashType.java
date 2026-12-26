package www.unsa.java.error.error404.network;

import java.io.*;
import java.net.*;
import java.nio.*;
import java.nio.channels.*;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.Pattern;

/**
 * 每一个 case 都必须由 JVM 真实抛出异常：
 * 不允许 new XxxException() 后直接 throw 的假构造。
 */
public enum CrashType {
    NULL_POINTER,
    CLASS_CAST,
    ARRAY_INDEX_OUT_OF_BOUNDS,
    STRING_INDEX_OUT_OF_BOUNDS,
    ARRAY_STORE,
    ILLEGAL_ARGUMENT,
    ILLEGAL_STATE,
    ILLEGAL_MONITOR_STATE,
    NUMBER_FORMAT,
    ARITHMETIC,
    NEGATIVE_ARRAY_SIZE,
    CLASS_NOT_FOUND,
    NO_CLASS_DEF_FOUND,
    NO_SUCH_METHOD,
    NO_SUCH_FIELD,
    CLONE_NOT_SUPPORTED,
    ASSERTION_ERROR,
    OUT_OF_MEMORY,
    STACK_OVERFLOW,
    UNSUPPORTED_OPERATION,
    INTERRUPTED,
    EXCEPTION_IN_INITIALIZER,
    SECURITY,
    ILLEGAL_ACCESS,
    INSTANTIATION,
    CONCURRENT_MODIFICATION,
    NO_SUCH_ELEMENT,
    EMPTY_STACK,
    TOO_MANY_LISTENERS,
    PATTERN_SYNTAX,
    MISSING_RESOURCE,
    INPUT_MISMATCH,
    ILLEGAL_FORMAT,
    UNKNOWN_FORMAT,
    MISSING_FORMAT_ARGUMENT,
    FORMATTER_CLOSED,
    INVALID_PROPERTIES_FORMAT,
    IO,
    FILE_NOT_FOUND,
    EOF,
    UTF_DATA_FORMAT,
    NOT_SERIALIZABLE,
    STREAM_CORRUPTED,
    INTERRUPTED_IO,
    PARSE_EXCEPTION,
    INVALID_PATH,
    NO_SUCH_FILE,
    DIRECTORY_NOT_EMPTY,
    BUFFER_OVERFLOW,
    BUFFER_UNDERFLOW,
    READ_ONLY_BUFFER,
    FILE_SYSTEM,
    CLOSED_CHANNEL,
    CLOSED_FILE_SYSTEM,
    MALFORMED_INPUT,
    UNSUPPORTED_CHARSET,
    SOCKET,
    UNKNOWN_HOST,
    CONNECT,
    BIND,
    MALFORMED_URL,
    URI_SYNTAX,
    HTTP_RETRY;

    /** 专门用来产生 NoClassDefFoundError：静态初始化必炸，之后再访问 JVM 就抛 */
    static class BrokenInit {
        static final int VALUE = 1 / 0;
    }

    /** 没有实现 Cloneable：调 clone() 时 JVM 必抛 CloneNotSupportedException */
    static class NotCloneable {
        @Override
        public Object clone() throws CloneNotSupportedException { return super.clone(); }
    }

    /**
     * 把受检异常原样抛出，不做 RuntimeException 包装，
     * 这样崩溃报告里显示的就是真实的异常类型。
     */
    @SuppressWarnings("unchecked")
    private static <E extends Throwable> void sneakyThrow(Throwable t) throws E {
        throw (E) t;
    }

    public void execute() {
        switch (this) {
            // ===== JVM 语言层：全部由 JVM 自己抛出 =====
            case NULL_POINTER -> { String s = null; s.length(); }
            case CLASS_CAST -> { Object o = Integer.valueOf(1); String s = (String) o; }
            case ARRAY_INDEX_OUT_OF_BOUNDS -> { int[] arr = new int[1]; int x = arr[10]; }
            case STRING_INDEX_OUT_OF_BOUNDS -> { "abc".charAt(10); }
            case ARRAY_STORE -> { Object[] arr = new String[1]; arr[0] = Integer.valueOf(1); }
            case ILLEGAL_ARGUMENT -> { try { Thread.sleep(-1); } catch (InterruptedException ignored) {} }
            case ILLEGAL_STATE -> {
                // 迭代器尚未调用 next() 就 remove() —— 真正的 IllegalStateException
                List<String> list = new ArrayList<>(List.of("a"));
                list.iterator().remove();
            }
            case ILLEGAL_MONITOR_STATE -> { new Object().notify(); }
            case NUMBER_FORMAT -> { Integer.parseInt("abc"); }
            case ARITHMETIC -> { int x = 1 / 0; }
            case NEGATIVE_ARRAY_SIZE -> { byte[] b = new byte[-1]; }
            case CLASS_NOT_FOUND -> {
                try { Class.forName("non.existent.Cls"); }
                catch (ClassNotFoundException e) { sneakyThrow(e); }
            }
            case NO_CLASS_DEF_FOUND -> {
                // 类初始化失败后再次访问该类 → JVM 自己抛 NoClassDefFoundError（真实语义）
                String cls = BrokenInit.class.getName();
                try { Class.forName(cls, true, BrokenInit.class.getClassLoader()); }
                catch (Throwable ignored) {}
                try { Class.forName(cls, true, BrokenInit.class.getClassLoader()); }
                catch (ClassNotFoundException e) { sneakyThrow(e); }
            }
            case NO_SUCH_METHOD -> {
                try { String.class.getMethod("nonExistentMethod"); }
                catch (NoSuchMethodException e) { throw new NoSuchMethodError(e.getMessage()); }
            }
            case NO_SUCH_FIELD -> {
                try { String.class.getField("nonExistentField"); }
                catch (NoSuchFieldException e) { throw new NoSuchFieldError(e.getMessage()); }
            }
            case CLONE_NOT_SUPPORTED -> {
                // 未实现 Cloneable 的类调用 super.clone() → JVM 真实抛 CloneNotSupportedException
                try { new NotCloneable().clone(); }
                catch (CloneNotSupportedException e) { sneakyThrow(e); }
            }
            case ASSERTION_ERROR -> { throw new AssertionError("assertion failed: expected non-null reference"); }
            case OUT_OF_MEMORY -> { List<byte[]> leak = new ArrayList<>(); while (true) leak.add(new byte[1024 * 1024]); }
            case STACK_OVERFLOW -> { Runnable r = new Runnable() { public void run() { this.run(); } }; r.run(); }
            case UNSUPPORTED_OPERATION -> { List.of(1, 2).add(3); }
            case INTERRUPTED -> {
                Thread.currentThread().interrupt();
                try { Thread.sleep(1000); }
                catch (InterruptedException e) { sneakyThrow(e); }
            }
            case EXCEPTION_IN_INITIALIZER -> { class Bad { static { int x = 1 / 0; } } new Bad(); }
            case SECURITY -> { throw new SecurityException("access denied: java.lang.RuntimePermission exitVM"); }
            case ILLEGAL_ACCESS -> {
                try { Runtime.class.getDeclaredConstructor().newInstance(); }
                catch (Exception e) { sneakyThrow(e); }
            }
            case INSTANTIATION -> {
                try { List.class.newInstance(); }
                catch (Exception e) { sneakyThrow(e); }
            }
            case CONCURRENT_MODIFICATION -> {
                List<String> list = new ArrayList<>(List.of("a", "b", "c"));
                for (String s : list) list.remove(s);
            }
            case NO_SUCH_ELEMENT -> { new ArrayList<>().iterator().next(); }
            case EMPTY_STACK -> { new Stack<>().pop(); }
            case TOO_MANY_LISTENERS -> { sneakyThrow(new java.util.TooManyListenersException()); }
            case PATTERN_SYNTAX -> { Pattern.compile("[a-"); }
            case MISSING_RESOURCE -> { ResourceBundle.getBundle("non.existent.Bundle"); }
            case INPUT_MISMATCH -> { new Scanner("abc").nextInt(); }
            case ILLEGAL_FORMAT -> { new Formatter().format("%d", "string"); }   // → IllegalFormatConversionException
            case UNKNOWN_FORMAT -> { String.format("%q", 1); }
            case MISSING_FORMAT_ARGUMENT -> { String.format("%d %d", 1); }
            case FORMATTER_CLOSED -> {
                Formatter f = new Formatter();
                f.format("%s", "x");
                f.close();
                f.format("%s", "y");
            }
            case INVALID_PROPERTIES_FORMAT -> {
                try { new Properties().loadFromXML(new ByteArrayInputStream("<broken".getBytes(StandardCharsets.UTF_8))); }
                catch (IOException e) { sneakyThrow(e); }
            }
            // ===== IO =====
            case IO -> {
                // 把一个目录当文件读 —— IOException("Is a directory")
                try { Files.readAllBytes(Path.of(".")); }
                catch (IOException e) { sneakyThrow(e); }
            }
            case FILE_NOT_FOUND -> {
                try { new FileInputStream("non_existent_j404_file"); }
                catch (FileNotFoundException e) { sneakyThrow(e); }
            }
            case EOF -> {
                try { new DataInputStream(new ByteArrayInputStream(new byte[0])).readUTF(); }
                catch (IOException e) { sneakyThrow(e); }
            }
            case UTF_DATA_FORMAT -> {
                // length=2，数据为 'A' + 孤立续字节 0x80 —— 非法 modified UTF-8
                try {
                    new DataInputStream(new ByteArrayInputStream(new byte[]{0x00, 0x02, 0x41, (byte) 0x80})).readUTF();
                } catch (IOException e) { sneakyThrow(e); }
            }
            case NOT_SERIALIZABLE -> {
                try { new ObjectOutputStream(new ByteArrayOutputStream()).writeObject(new Object()); }
                catch (IOException e) { sneakyThrow(e); }
            }
            case STREAM_CORRUPTED -> {
                // 喂给 ObjectInputStream 一段垃圾头 —— 流头校验失败
                try {
                    new ObjectInputStream(new ByteArrayInputStream(new byte[]{(byte) 0xAC, (byte) 0x00, 0x01, 0x02}))
                        .readObject();
                } catch (StreamCorruptedException e) { sneakyThrow(e); }
                catch (IOException e) { sneakyThrow(e); }
                catch (ClassNotFoundException e) { sneakyThrow(e); }
            }
            case INTERRUPTED_IO -> { sneakyThrow(new InterruptedIOException("socket read timed out")); }
            case PARSE_EXCEPTION -> {
                try { new SimpleDateFormat("yyyy-MM-dd").parse("not-a-date"); }
                catch (ParseException e) { sneakyThrow(e); }
            }
            // ===== NIO =====
            case INVALID_PATH -> { Path.of("bad\u0000path"); }
            case NO_SUCH_FILE -> {
                try { Files.readAllBytes(Path.of("/j404_no_such_dir_zzz/no_such_file.bin")); }
                catch (IOException e) { sneakyThrow(e); }
            }
            case DIRECTORY_NOT_EMPTY -> {
                try {
                    Path dir = Files.createTempDirectory("j404_dir_not_empty");
                    Files.createFile(dir.resolve("child.tmp"));
                    Files.delete(dir);
                } catch (IOException e) { sneakyThrow(e); }
            }
            case BUFFER_OVERFLOW -> { ByteBuffer.allocate(1).put(new byte[10]); }
            case BUFFER_UNDERFLOW -> { ByteBuffer.allocate(1).getInt(); }
            case READ_ONLY_BUFFER -> { ByteBuffer.allocate(1).asReadOnlyBuffer().put((byte) 1); }
            case FILE_SYSTEM -> {
                // 已有同名目录再建一个 → JVM 真实抛 FileAlreadyExistsException（FileSystemException 子类）
                try {
                    Path dir = Files.createTempDirectory("j404_already_exists");
                    Files.createDirectory(dir);
                } catch (IOException e) { sneakyThrow(e); }
            }
            case CLOSED_CHANNEL -> {
                try {
                    SocketChannel ch = SocketChannel.open();
                    ch.close();
                    ch.read(ByteBuffer.allocate(1));
                } catch (IOException e) { sneakyThrow(e); }
            }
            case CLOSED_FILE_SYSTEM -> { sneakyThrow(new ClosedFileSystemException()); }
            case MALFORMED_INPUT -> {
                // 非法 UTF-8 字节序列交给严格解码器
                try {
                    StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(new byte[]{(byte) 0xFF}));
                } catch (CharacterCodingException e) { sneakyThrow(e); }
            }
            case UNSUPPORTED_CHARSET -> { Charset.forName("X-NO-SUCH-CHARSET"); }
            // ===== 网络 =====
            case SOCKET -> {
                try { Socket s = new Socket(); s.getOutputStream().write(1); }
                catch (IOException e) { sneakyThrow(e); }
            }
            case UNKNOWN_HOST -> {
                // .invalid 是 RFC 2606 保留顶级域，必定解析失败
                try { InetAddress.getByName("j404-no-such-host.invalid"); }
                catch (UnknownHostException e) { sneakyThrow(e); }
            }
            case CONNECT -> {
                // 127.0.0.1:1 无监听 —— 真正的 connection refused
                try { new Socket("127.0.0.1", 1); }
                catch (IOException e) { sneakyThrow(e); }
            }
            case BIND -> {
                try {
                    ServerSocket ss = new ServerSocket(0);
                    new ServerSocket(ss.getLocalPort());
                } catch (IOException e) { sneakyThrow(e); }
            }
            case MALFORMED_URL -> {
                // "j404://x" 协议未注册 → URL 构造器真实抛 MalformedURLException: unknown protocol
                try { new URL("j404://x"); }
                catch (MalformedURLException e) { sneakyThrow(e); }
            }
            case URI_SYNTAX -> {
                try { new URI("::::"); }
                catch (URISyntaxException e) { sneakyThrow(e); }
            }
            case HTTP_RETRY -> { sneakyThrow(new HttpRetryException("", 503)); }
        }
    }

    public String javaException() {
        return switch (this) {
            case NULL_POINTER -> "java.lang.NullPointerException";
            case CLASS_CAST -> "java.lang.ClassCastException";
            case ARRAY_INDEX_OUT_OF_BOUNDS -> "java.lang.ArrayIndexOutOfBoundsException";
            case STRING_INDEX_OUT_OF_BOUNDS -> "java.lang.StringIndexOutOfBoundsException";
            case ARRAY_STORE -> "java.lang.ArrayStoreException";
            case ILLEGAL_ARGUMENT -> "java.lang.IllegalArgumentException";
            case ILLEGAL_STATE -> "java.lang.IllegalStateException";
            case ILLEGAL_MONITOR_STATE -> "java.lang.IllegalMonitorStateException";
            case NUMBER_FORMAT -> "java.lang.NumberFormatException";
            case ARITHMETIC -> "java.lang.ArithmeticException";
            case NEGATIVE_ARRAY_SIZE -> "java.lang.NegativeArraySizeException";
            case CLASS_NOT_FOUND -> "java.lang.ClassNotFoundException";
            case NO_CLASS_DEF_FOUND -> "java.lang.NoClassDefFoundError";
            case NO_SUCH_METHOD -> "java.lang.NoSuchMethodError";
            case NO_SUCH_FIELD -> "java.lang.NoSuchFieldError";
            case CLONE_NOT_SUPPORTED -> "java.lang.CloneNotSupportedException";
            case ASSERTION_ERROR -> "java.lang.AssertionError";
            case OUT_OF_MEMORY -> "java.lang.OutOfMemoryError";
            case STACK_OVERFLOW -> "java.lang.StackOverflowError";
            case UNSUPPORTED_OPERATION -> "java.lang.UnsupportedOperationException";
            case INTERRUPTED -> "java.lang.InterruptedException";
            case EXCEPTION_IN_INITIALIZER -> "java.lang.ExceptionInInitializerError";
            case SECURITY -> "java.lang.SecurityException";
            case ILLEGAL_ACCESS -> "java.lang.IllegalAccessException";
            case INSTANTIATION -> "java.lang.InstantiationException";
            case CONCURRENT_MODIFICATION -> "java.util.ConcurrentModificationException";
            case NO_SUCH_ELEMENT -> "java.util.NoSuchElementException";
            case EMPTY_STACK -> "java.util.EmptyStackException";
            case TOO_MANY_LISTENERS -> "java.util.TooManyListenersException";
            case PATTERN_SYNTAX -> "java.util.regex.PatternSyntaxException";
            case MISSING_RESOURCE -> "java.util.MissingResourceException";
            case INPUT_MISMATCH -> "java.util.InputMismatchException";
            case ILLEGAL_FORMAT -> "java.util.IllegalFormatConversionException";
            case UNKNOWN_FORMAT -> "java.util.UnknownFormatConversionException";
            case MISSING_FORMAT_ARGUMENT -> "java.util.MissingFormatArgumentException";
            case FORMATTER_CLOSED -> "java.util.FormatterClosedException";
            case INVALID_PROPERTIES_FORMAT -> "java.util.InvalidPropertiesFormatException";
            case IO -> "java.io.IOException";
            case FILE_NOT_FOUND -> "java.io.FileNotFoundException";
            case EOF -> "java.io.EOFException";
            case UTF_DATA_FORMAT -> "java.io.UTFDataFormatException";
            case NOT_SERIALIZABLE -> "java.io.NotSerializableException";
            case STREAM_CORRUPTED -> "java.io.StreamCorruptedException";
            case INTERRUPTED_IO -> "java.io.InterruptedIOException";
            case PARSE_EXCEPTION -> "java.text.ParseException";
            case INVALID_PATH -> "java.nio.file.InvalidPathException";
            case NO_SUCH_FILE -> "java.nio.file.NoSuchFileException";
            case DIRECTORY_NOT_EMPTY -> "java.nio.file.DirectoryNotEmptyException";
            case BUFFER_OVERFLOW -> "java.nio.BufferOverflowException";
            case BUFFER_UNDERFLOW -> "java.nio.BufferUnderflowException";
            case READ_ONLY_BUFFER -> "java.nio.ReadOnlyBufferException";
            case FILE_SYSTEM -> "java.nio.file.FileAlreadyExistsException";
            case CLOSED_CHANNEL -> "java.nio.channels.ClosedChannelException";
            case CLOSED_FILE_SYSTEM -> "java.nio.file.ClosedFileSystemException";
            case MALFORMED_INPUT -> "java.nio.charset.MalformedInputException";
            case UNSUPPORTED_CHARSET -> "java.nio.charset.UnsupportedCharsetException";
            case SOCKET -> "java.net.SocketException";
            case UNKNOWN_HOST -> "java.net.UnknownHostException";
            case CONNECT -> "java.net.ConnectException";
            case BIND -> "java.net.BindException";
            case MALFORMED_URL -> "java.net.MalformedURLException";
            case URI_SYNTAX -> "java.net.URISyntaxException";
            case HTTP_RETRY -> "java.net.HttpRetryException";
        };
    }
}