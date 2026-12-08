(async () => {
  try {
    const specificationURL = new URL("openapi.json", window.location.href);
    const response = await fetch(specificationURL);
    if (!response.ok) throw new Error(`OpenAPI request failed (${response.status})`);
    const specification = await response.json();
    // Use the browser-visible parent of /docs/, preserving proxy prefixes.
    // No forwarding headers or hardcoded hostnames are needed.
    specification.servers = [{
      url: new URL("../", specificationURL).href.replace(/\/$/, ""),
      description: "Current API server"
    }];
    window.ui = SwaggerUIBundle({
      spec: specification,
      dom_id: "#swagger-ui",
      deepLinking: true,
      validatorUrl: null,
      persistAuthorization: false
    });
  } catch (error) {
    document.getElementById("swagger-ui").textContent =
      `Unable to load API documentation: ${error.message}`;
  }
})();
