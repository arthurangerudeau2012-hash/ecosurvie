package fr.ecosurvie.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import fr.ecosurvie.EcoSurvie;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Supplier;

/** Lecture / ecriture JSON dans config/ecosurvie/ (ecriture atomique + sauvegarde si fichier corrompu). */
public final class Store {
	public static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	private Store() {
	}

	public static Path dir() {
		Path d = FabricLoader.getInstance().getConfigDir().resolve("ecosurvie");
		try {
			Files.createDirectories(d);
		} catch (IOException e) {
			EcoSurvie.LOG.error("Impossible de creer le dossier {}", d, e);
		}
		return d;
	}

	public static synchronized <T> T load(String file, Class<T> type, Supplier<T> def) {
		Path p = dir().resolve(file);
		if (!Files.exists(p)) {
			T d = def.get();
			save(file, d);
			return d;
		}
		try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
			T t = GSON.fromJson(r, type);
			if (t == null) {
				throw new IllegalStateException("fichier vide");
			}
			return t;
		} catch (Exception e) {
			EcoSurvie.LOG.error("Fichier {} illisible ({}). Sauvegarde puis recreation.", file, e.getMessage());
			try {
				Files.move(p, dir().resolve(file + ".corrompu-" + System.currentTimeMillis()), StandardCopyOption.REPLACE_EXISTING);
			} catch (IOException ignored) {
			}
			T d = def.get();
			save(file, d);
			return d;
		}
	}

	public static synchronized void save(String file, Object data) {
		Path p = dir().resolve(file);
		Path tmp = dir().resolve(file + ".tmp");
		try {
			try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
				GSON.toJson(data, w);
			}
			try {
				Files.move(tmp, p, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException e) {
				Files.move(tmp, p, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			EcoSurvie.LOG.error("Impossible de sauvegarder {}", file, e);
		}
	}

	/** Ajoute une ligne dans logs/ecosurvie-transactions.log */
	public static synchronized void log(String line) {
		try {
			Path logs = FabricLoader.getInstance().getGameDir().resolve("logs");
			Files.createDirectories(logs);
			String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
			Files.writeString(logs.resolve("ecosurvie-transactions.log"), "[" + stamp + "] " + line + System.lineSeparator(),
					StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
		} catch (IOException e) {
			EcoSurvie.LOG.warn("Impossible d'ecrire le log de transactions", e);
		}
	}
}
