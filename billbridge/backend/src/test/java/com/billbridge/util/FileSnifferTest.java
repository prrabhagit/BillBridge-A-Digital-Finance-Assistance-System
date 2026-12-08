package com.billbridge.util;

import static org.assertj.core.api.Assertions.assertThat;

import com.billbridge.util.FileSniffer.DocType;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class FileSnifferTest {

    @Test
    void detectsJpegPngAndPdfByMagicBytes() {
        assertThat(FileSniffer.detect(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0})).contains(DocType.JPEG);
        assertThat(FileSniffer.detect(new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D})).contains(DocType.PNG);
        assertThat(FileSniffer.detect("%PDF-1.7".getBytes(StandardCharsets.US_ASCII))).contains(DocType.PDF);
    }

    @Test
    void rejectsExecutablesScriptsAndTinyInputRegardlessOfClaimedType() {
        assertThat(FileSniffer.detect("MZ\u0090\u0000".getBytes(StandardCharsets.ISO_8859_1))).isEmpty();
        assertThat(FileSniffer.detect("<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8))).isEmpty();
        assertThat(FileSniffer.detect(new byte[]{1, 2})).isEmpty();
        assertThat(FileSniffer.detect(null)).isEmpty();
    }
}
