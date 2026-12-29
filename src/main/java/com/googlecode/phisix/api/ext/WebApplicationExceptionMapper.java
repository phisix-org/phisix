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

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.ResponseBuilder;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import com.google.gson.JsonObject;

/**
 * Keeps the status of a {@link WebApplicationException}, such as 404. Without
 * this, {@link GeneralExceptionMapper} turns it into a 500, and App Engine
 * restarts an instance that returns too many of those in a row.
 * 
 * @author Edge Dalmacio
 */
@Provider
public class WebApplicationExceptionMapper implements ExceptionMapper<WebApplicationException> {

	@Override
	public Response toResponse(WebApplicationException exception) {
		Response response = exception.getResponse();
		if (response.getStatus() < 400) {
			return response;
		}
		JsonObject error = new JsonObject();
		error.addProperty("error", exception.getMessage());
		ResponseBuilder builder = Response.status(response.getStatus())
				.entity(error.toString())
				.type(MediaType.APPLICATION_JSON_TYPE);
		String allow = response.getHeaderString(HttpHeaders.ALLOW);
		if (allow != null) {
			builder.header(HttpHeaders.ALLOW, allow);
		}
		return builder.build();
	}

}
