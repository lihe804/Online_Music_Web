package com.soundemotion;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSException;
import com.aliyun.oss.model.GetObjectRequest;
import com.aliyun.oss.model.OSSObject;
import com.aliyun.oss.model.ObjectMetadata;
import com.soundemotion.common.exception.GlobalExceptionHandler;
import com.soundemotion.config.MediaProperties;
import com.soundemotion.controller.OssMediaController;
import java.io.ByteArrayInputStream;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class OssMediaControllerTest {

    private final byte[] source = buildSourceBytes();

    private MockMvc buildMockMvc(OSS oss) {
        MediaProperties properties = new MediaProperties("oss", "", "", "",
                new MediaProperties.Oss("https://oss-cn-beijing.aliyuncs.com", "online-music-web",
                        "ak", "sk", null, "sound-emotion"));
        return MockMvcBuilders.standaloneSetup(new OssMediaController(oss, properties))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private static byte[] buildSourceBytes() {
        byte[] data = new byte[1000];
        for (int i = 0; i < data.length; i++) data[i] = (byte) (i % 251);
        return data;
    }

    @Test
    void fullAndRangeRequestsStreamExpectedBytes() throws Exception {
        OSS oss = mock(OSS.class);
        when(oss.getObjectMetadata(eq("online-music-web"), eq("sound-emotion/audio/test.mp3")))
                .thenAnswer(inv -> metadata(1000, "audio/mpeg"));
        when(oss.getObject(any(GetObjectRequest.class))).thenAnswer(inv -> {
            GetObjectRequest req = inv.getArgument(0);
            long[] r = req.getRange();
            long start = (r != null && r.length >= 1) ? r[0] : 0;
            long end = (r != null && r.length >= 2) ? r[1] : source.length - 1;
            int len = (int) (end - start + 1);
            OSSObject object = new OSSObject();
            object.setObjectContent(new ByteArrayInputStream(source, (int) start, len));
            return object;
        });

        MockMvc mvc = buildMockMvc(oss);
        mvc.perform(get("/media/audio/test.mp3"))
                .andExpect(status().isOk())
                .andExpect(header().string("Accept-Ranges", "bytes"))
                .andExpect(header().string("Content-Length", "1000"))
                .andExpect(content().bytes(source));

        mvc.perform(get("/media/audio/test.mp3").header("Range", "bytes=100-199"))
                .andExpect(status().isPartialContent())
                .andExpect(header().string("Content-Range", "bytes 100-199/1000"))
                .andExpect(header().string("Content-Length", "100"));

        mvc.perform(get("/media/audio/test.mp3").header("Range", "bytes=-100"))
                .andExpect(status().isPartialContent())
                .andExpect(header().string("Content-Range", "bytes 900-999/1000"));

        mvc.perform(get("/media/audio/test.mp3").header("Range", "bytes=2000-3000"))
                .andExpect(status().isRequestedRangeNotSatisfiable())
                .andExpect(header().string("Content-Range", "bytes */1000"));
    }

    @Test
    void missingOrUnsafeObjectsReturn404() throws Exception {
        OSS oss = mock(OSS.class);
        OSSException notFound = mock(OSSException.class);
        when(notFound.getErrorCode()).thenReturn("NoSuchKey");
        when(oss.getObjectMetadata(eq("online-music-web"), eq("sound-emotion/covers/missing.png")))
                .thenThrow(notFound);

        MockMvc mvc = buildMockMvc(oss);
        mvc.perform(get("/media/covers/missing.png"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/media/covers/.."))
                .andExpect(status().isNotFound());
    }

    private ObjectMetadata metadata(long length, String type) {
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentLength(length);
        metadata.setContentType(type);
        return metadata;
    }
}
