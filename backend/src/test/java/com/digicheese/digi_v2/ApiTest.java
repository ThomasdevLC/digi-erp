package com.digicheese.digi_v2;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.ResultActions;

// Requests to the API, shared by the tests of the controllers and the integration tests
public abstract class ApiTest {

    @Autowired
    private MockMvc mockMvc;

    protected ResultActions perform(RequestBuilder request) throws Exception {
        return mockMvc.perform(request);
    }

    protected ResultActions send(HttpMethod method, String path) throws Exception {
        return perform(request(method, path));
    }

    protected ResultActions send(HttpMethod method, String path, String body) throws Exception {
        return perform(
                request(method, path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    protected static String content(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    protected static int idOf(ResultActions result) throws Exception {
        return JsonPath.read(content(result), "$.id");
    }
}
