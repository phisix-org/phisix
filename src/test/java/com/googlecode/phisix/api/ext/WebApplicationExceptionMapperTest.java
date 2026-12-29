/**
 * Copyright 2012 the original author or authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.googlecode.phisix.api.ext;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Date;

import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.ext.Provider;

import org.jboss.resteasy.mock.MockDispatcherFactory;
import org.jboss.resteasy.mock.MockHttpRequest;
import org.jboss.resteasy.mock.MockHttpResponse;
import org.jboss.resteasy.spi.Dispatcher;
import org.junit.Before;
import org.junit.Test;

import com.googlecode.phisix.api.model.Stocks;
import com.googlecode.phisix.api.repository.StocksRepository;
import com.googlecode.phisix.api.resource.StocksResource;

public class WebApplicationExceptionMapperTest {

	private static final String NOT_FOUND = "{\"error\":\"HTTP 404 Not Found\"}";

	private StocksRepository repository;
	private Dispatcher dispatcher;

	@Before
	public void setUp() {
		repository = mock(StocksRepository.class);
		dispatcher = MockDispatcherFactory.createDispatcher();
		dispatcher.getRegistry().addSingletonResource(new StocksResource(repository));
		dispatcher.getProviderFactory().registerProvider(GeneralExceptionMapper.class);
		dispatcher.getProviderFactory().registerProvider(WebApplicationExceptionMapper.class);
	}

	@Test
	public void isDiscoverable() {
		assertTrue(WebApplicationExceptionMapper.class.isAnnotationPresent(Provider.class));
	}

	@Test
	public void missingStockIsNotFound() throws Exception {
		when(repository.findAll()).thenReturn(new Stocks());

		assertNotFound(invoke(MockHttpRequest.get("/stocks/NOSUCH")));
	}

	@Test
	public void missingDateIsNotFound() throws Exception {
		when(repository.findBySymbolAndTradingDate(eq("BDO"), any(Date.class))).thenThrow(new NotFoundException());

		assertNotFound(invoke(MockHttpRequest.get("/stocks/BDO.2026-12-27").header("X-Appengine-Country", "PH")));
	}

	@Test
	public void unknownPathIsNotFound() throws Exception {
		assertEquals(404, invoke(MockHttpRequest.get("/nosuchpage")).getStatus());
	}

	@Test
	public void wrongMethodKeepsAllowHeader() throws Exception {
		MockHttpResponse response = invoke(MockHttpRequest.delete("/stocks/BDO"));

		assertEquals(405, response.getStatus());
		assertTrue(response.getOutputHeaders().getFirst("Allow").toString().contains("GET"));
	}

	@Test
	public void optionsStillSucceeds() throws Exception {
		assertEquals(200, invoke(MockHttpRequest.options("/stocks/BDO")).getStatus());
	}

	@Test
	public void unexpectedErrorIsStillServerError() throws Exception {
		when(repository.findAll()).thenThrow(new IllegalStateException("boom"));

		assertEquals(500, invoke(MockHttpRequest.get("/stocks")).getStatus());
	}

	private MockHttpResponse invoke(MockHttpRequest request) {
		MockHttpResponse response = new MockHttpResponse();
		dispatcher.invoke(request, response);
		return response;
	}

	private static void assertNotFound(MockHttpResponse response) throws Exception {
		assertEquals(404, response.getStatus());
		assertEquals("application/json", response.getOutputHeaders().getFirst("Content-Type").toString());
		assertEquals(NOT_FOUND, response.getContentAsString());
	}

}
