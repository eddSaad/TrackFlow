package com.TrackFlow.network;

import com.TrackFlow.network.entities.City;
import com.TrackFlow.network.entities.Warehouse;
import com.TrackFlow.network.repositories.CityRepository;
import com.TrackFlow.network.repositories.WarehouseRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class NetworkApiTest extends NetworkIntegrationTest {

    private static final String AGENCIES = API + "/admin/agencies";
    private static final String CITIES = API + "/admin/cities";
    private static final String NEW_CITY = """
            {"code":"%s","nameFr":"Azrou","nameAr":"أزرو","regionCode":"%s","latitude":33.43,"longitude":-5.22}""";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private CityRepository cityRepository;
    @Autowired
    private WarehouseRepository warehouseRepository;

    // --- security ---

    @Test
    void withoutToken_returns401() throws Exception {
        mockMvc.perform(get(API + "/regions")).andExpect(status().isUnauthorized());
        mockMvc.perform(get(AGENCIES)).andExpect(status().isUnauthorized());
    }

    @Test
    void cities_arePublic() throws Exception {
        mockMvc.perform(get(API + "/cities")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(36)));
        mockMvc.perform(get(API + "/cities").param("region", "MA-07"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(4)));
    }

    @Test
    void allTheOtherUrls_needALogin() throws Exception {
        for (MockHttpServletRequestBuilder request : List.of(
                get(API + "/regions"), get(API + "/cities/MAR"), get(API + "/cities/"), post(API + "/cities"),
                get(API + "/agencies").param("city", "MAR"), get(API + "/agencies/" + UUID.randomUUID()),
                get(API + "/distance").param("from", "MAR").param("to", "CAS"),
                get(AGENCIES), post(AGENCIES), put(AGENCIES + "/" + UUID.randomUUID()),
                patch(AGENCIES + "/" + UUID.randomUUID() + "/active"), post(CITIES))) {
            mockMvc.perform(request).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void agentOnAdminRoute_returns403() throws Exception {
        as("AGENT", get(AGENCIES)).andExpect(status().isForbidden());
        as("AGENT", json(post(AGENCIES), agency("MAR-TEST", "Test", "MAR"))).andExpect(status().isForbidden());
    }

    @Test
    void adminOnAdminRoute_isAccepted() throws Exception {
        as("ADMIN", get(AGENCIES)).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(41)));
    }

    // --- regions and cities ---

    @Test
    void anyLoggedInUser_readsRegionsAndCities() throws Exception {
        as("CUSTOMER", get(API + "/regions")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(12)));
        as("CUSTOMER", get(API + "/cities")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(36)));
        as("CUSTOMER", get(API + "/cities").param("region", "MA-07"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code", contains("BGR", "ESS", "MAR", "SAF")));
    }

    @Test
    void city_isFoundByCode() throws Exception {
        as("SERVICE", get(API + "/cities/MAR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("MAR"))
                .andExpect(jsonPath("$.regionCode").value("MA-07"));
        as("SERVICE", get(API + "/cities/XXX")).andExpect(status().isNotFound());
    }

    @Test
    void unknownRegionOrCity_returns404() throws Exception {
        as("AGENT", get(API + "/cities").param("region", "XXX")).andExpect(status().isNotFound());
        as("AGENT", get(API + "/agencies").param("city", "XXX")).andExpect(status().isNotFound());
        as("ADMIN", json(post(CITIES), NEW_CITY.formatted("AZR", "XXX"))).andExpect(status().isNotFound());
        as("ADMIN", json(post(AGENCIES), agency("XXX-TEST", "Test", "XXX"))).andExpect(status().isNotFound());
    }

    @Test
    void newCity_getsExactlyOneWarehouse() throws Exception {
        as("ADMIN", json(post(CITIES), NEW_CITY.formatted("AZR", "MA-03")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.regionCode").value("MA-03"));

        assertThat(warehouseRepository.countByCityCode("AZR")).isEqualTo(1);
    }

    @Test
    void secondWarehouseInACity_isRefusedByTheDatabase() {
        City marrakech = cityRepository.findByCode("MAR").orElseThrow();

        assertThatThrownBy(() -> warehouseRepository.saveAndFlush(new Warehouse(marrakech)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void duplicateCityCode_returns409() throws Exception {
        as("ADMIN", json(post(CITIES), NEW_CITY.formatted("MAR", "MA-03"))).andExpect(status().isConflict());
    }

    // --- agencies ---

    @Test
    void inactiveAgency_isHiddenFromTheList_butFoundById() throws Exception {
        String id = createAgency("MAR-TEST", "Test", "MAR");

        as("ADMIN", json(patch(AGENCIES + "/" + id + "/active"), "{\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        as("AGENT", get(API + "/agencies").param("city", "MAR"))
                .andExpect(jsonPath("$[*].code", not(hasItem("MAR-TEST"))));
        as("AGENT", get(API + "/agencies/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
        as("ADMIN", get(AGENCIES).param("city", "MAR").param("active", "false"))
                .andExpect(jsonPath("$[*].code", contains("MAR-TEST")));
    }

    @Test
    void duplicateNameInTheSameCity_isRefused() throws Exception {
        as("ADMIN", json(post(AGENCIES), agency("MAR-GUELIZ-2", "guéliz", "MAR"))).andExpect(status().isConflict());
        as("ADMIN", json(post(AGENCIES), agency("SAF-GUELIZ", "Guéliz", "SAF"))).andExpect(status().isCreated());

        String id = createAgency("MAR-TEST", "Test", "MAR");
        as("ADMIN", json(put(AGENCIES + "/" + id), update("Guéliz"))).andExpect(status().isConflict());
    }

    @Test
    void duplicateCode_isRefused() throws Exception {
        as("ADMIN", json(post(AGENCIES), agency("MAR-GUELIZ", "Other", "MAR"))).andExpect(status().isConflict());
    }

    @Test
    void update_changesTheAgencyButNotItsCity() throws Exception {
        String id = createAgency("MAR-TEST", "Test", "MAR");

        as("ADMIN", json(put(AGENCIES + "/" + id), """
                {"name":"Test","address":"2 rue du Test","phone":"+212500009999","cityCode":"CAS"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value("+212500009999"))
                .andExpect(jsonPath("$.address").value("2 rue du Test"))
                .andExpect(jsonPath("$.cityCode").value("MAR"));
    }

    @Test
    void invalidRequests_return400() throws Exception {
        as("ADMIN", json(post(AGENCIES), "{}")).andExpect(status().isBadRequest());
        as("ADMIN", json(post(CITIES), "{}")).andExpect(status().isBadRequest());
        as("ADMIN", json(patch(AGENCIES + "/00000000-0000-0000-0000-000000000000/active"), "{}"))
                .andExpect(status().isBadRequest());
        as("AGENT", get(API + "/agencies/not-an-id")).andExpect(status().isBadRequest());
        as("AGENT", get(API + "/agencies")).andExpect(status().isBadRequest());
    }

    private String createAgency(String code, String name, String cityCode) throws Exception {
        String body = as("ADMIN", json(post(AGENCIES), agency(code, name, cityCode)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private ResultActions as(String role, MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role))));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static String agency(String code, String name, String cityCode) {
        return """
                {"code":"%s","name":"%s","cityCode":"%s","address":"1 rue du Test","phone":"+212500009998"}"""
                .formatted(code, name, cityCode);
    }

    private static String update(String name) {
        return """
                {"name":"%s","address":"1 rue du Test","phone":"+212500009998"}""".formatted(name);
    }
}
