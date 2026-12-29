import { readFileSync } from "node:fs";
import { describe, expect, it } from "vitest";

const read = (path: string) => readFileSync(new URL(`../../functions/${path}`, import.meta.url), "utf8");

/** La exigencia de App Check en las funciones que llama la app. Se lee el código: importarlo pide firebase-functions. */
describe("App Check en las callables", () => {
    it("todas usan las opciones comunes, que llevan la exigencia", () => {
        const options = [...read("src/index.ts").matchAll(/= onCall\(\s*([^,\s]+)/g)].map((match) => match[1]);
        expect(options.length).toBeGreaterThanOrEqual(4);
        expect(new Set(options)).toEqual(new Set(["CALLABLE"]));
    });

    it("producción la enciende", () => {
        expect(read(".env.apark-617fd")).toMatch(/^ENFORCE_APP_CHECK=true$/m);
    });
});
