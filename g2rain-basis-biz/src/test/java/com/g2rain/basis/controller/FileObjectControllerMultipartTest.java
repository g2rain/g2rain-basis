package com.g2rain.basis.controller;

import com.g2rain.basis.service.FileObjectService;
import com.g2rain.basis.vo.FileObjectVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 确认 {@code FileObjectApi#upload} 的 {@code contentType} 在服务端等同于原 {@code consumes}。
 *
 * @author alpha
 * @since 2026/12/14
 */
@ExtendWith(MockitoExtension.class)
class FileObjectControllerMultipartTest {

    @Mock
    private FileObjectService fileObjectService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        FileObjectController controller = new FileObjectController();
        ReflectionTestUtils.setField(controller, "fileObjectService", fileObjectService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void upload_multipart_shouldHitController() throws Exception {
        FileObjectVo vo = new FileObjectVo();
        vo.setId(1L);
        when(fileObjectService.upload(any(), any(), any(), any(), any())).thenReturn(vo);

        mockMvc.perform(multipart("/file_object/upload")
                .file(new MockMultipartFile("file", "a.txt", "text/plain", "hi".getBytes())))
            .andExpect(status().isOk());

        verify(fileObjectService).upload(any(), any(), any(), any(), any());
    }

    @Test
    void upload_json_shouldReturn415() throws Exception {
        mockMvc.perform(post("/file_object/upload")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isUnsupportedMediaType());

        verifyNoInteractions(fileObjectService);
    }
}
