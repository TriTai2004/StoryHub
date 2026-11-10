package story.feature.post;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import story.config.CustomUserDetailsService;
import story.config.SecurityConfig;
import story.exception.GlobalExceptionHandler;
import story.feature.auth.services.service.ISessionService;
import story.feature.post.controllers.PostController;
import story.feature.post.dto.req.CreatePostRequest;
import story.feature.post.dto.req.UpdatePostRequest;
import story.feature.post.services.service.IPostService;
import story.security.GoogleLoginSuccessHandler;
import story.security.JwtService;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitWebConfig(PostControllerTest.TestConfig.class)
class PostControllerTest {
    @Autowired WebApplicationContext context;
    @Autowired IPostService service;
    @Autowired story.feature.post.services.service.IPostRevisionQueryService revisionService;
    MockMvc mvc;
    private static final UUID ID = UUID.randomUUID();

    @BeforeEach
    void setup() {
        reset(service);
        reset(revisionService);
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void anonymousReadsBindSearchAndPagination() throws Exception {
        mvc.perform(get("/api/v1/posts")).andExpect(status().isOk());
        verify(service).getAll(new story.feature.post.filter.PostFilter(null, null, null, null, null, null, null, null),
                PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "createdAt", "id")));
        mvc.perform(get("/api/v1/posts").param("content", "coffee").param("username", "alice")
                .param("placeName", "Saigon").param("page", "2").param("size", "10").param("sort", "createdAt,asc"))
                .andExpect(status().isOk());
        verify(service).getAll(new story.feature.post.filter.PostFilter(null, "coffee", "alice", "Saigon", null, null, null, null), PageRequest.of(2, 10, Sort.by("createdAt").ascending()));
        mvc.perform(get("/api/v1/posts/{postId}", ID)).andExpect(status().isOk());
        verify(service).getById(ID);
    }

    @Test
    void writesRequireAuthentication() throws Exception {
        mvc.perform(post("/api/v1/posts").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"content\":\"Hello\"}")).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/v1/posts/{postId}", ID).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/v1/posts/{postId}", ID).with(csrf())).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    void bindsExtendedFiltersAndRejectsInvalidDates() throws Exception {
        mvc.perform(get("/api/v1/posts").param("keyword", "coffee")
                .param("authorId", ID.toString()).param("placeId", ID.toString())
                .param("createdFrom", "2026-11-01T00:00:00Z").param("createdTo", "2026-11-10T00:00:00Z"))
                .andExpect(status().isOk());
        verify(service).getAll(eq(new story.feature.post.filter.PostFilter("coffee", null, null, null, ID, ID,
                java.time.Instant.parse("2026-11-01T00:00:00Z"), java.time.Instant.parse("2026-11-10T00:00:00Z"))), any());
        reset(service);
        mvc.perform(get("/api/v1/posts").param("createdFrom", "invalid")).andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void writesRequireCsrf() throws Exception {
        mvc.perform(post("/api/v1/posts").with(user("alice")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"content\":\"Hello\"}")).andExpect(status().isForbidden());
        mvc.perform(put("/api/v1/posts/{postId}", ID).with(user("alice")).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/posts/{postId}", ID).with(user("alice"))).andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void authenticatedWritesBindRequestsAndReturnSuccess() throws Exception {
        mvc.perform(post("/api/v1/posts").with(user("alice")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"content\":\"Hello\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.success").value(true));
        verify(service).create(new CreatePostRequest("Hello", null));
        mvc.perform(put("/api/v1/posts/{postId}", ID).with(user("alice")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"Updated\"}"))
                .andExpect(status().isOk());
        verify(service).update(ID, new UpdatePostRequest("Updated", null));
        mvc.perform(delete("/api/v1/posts/{postId}", ID).with(user("alice")).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
        verify(service).delete(ID);
    }

    @Test
    void rejectsBlankContentAndInvalidId() throws Exception {
        mvc.perform(post("/api/v1/posts").with(user("alice")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"content\":\" \"}")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/posts/not-a-uuid")).andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void revisionRouteIsAdminOnly() throws Exception {
        mvc.perform(get("/api/v1/admin/posts/{postId}/revisions", ID)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/admin/posts/{postId}/revisions", ID).with(user("alice").roles("USER")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(revisionService);
        mvc.perform(get("/api/v1/admin/posts/{postId}/revisions", ID).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
        verify(revisionService).getByPostId(ID, PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "versionNo")));
    }

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    @EnableSpringDataWebSupport
    @Import({SecurityConfig.class, PostController.class, story.feature.post.controllers.PostRevisionController.class, GlobalExceptionHandler.class})
    static class TestConfig {
        @Bean story.feature.post.services.service.IPostRevisionQueryService revisionQueryService() {
            return mock(story.feature.post.services.service.IPostRevisionQueryService.class);
        }
        @Bean IPostService postService() { return mock(IPostService.class); }
        @Bean JwtService jwtService() { return mock(JwtService.class); }
        @Bean CustomUserDetailsService userDetailsService() { return mock(CustomUserDetailsService.class); }
        @Bean ISessionService sessionService() { return mock(ISessionService.class); }
        @Bean GoogleLoginSuccessHandler googleLoginSuccessHandler() { return mock(GoogleLoginSuccessHandler.class); }
        @Bean ClientRegistrationRepository clientRegistrationRepository() { return mock(ClientRegistrationRepository.class); }
    }
}
