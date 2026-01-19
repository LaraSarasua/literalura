package com.alura.literalura.principal;

import com.alura.literalura.dto.DatosAutor;
import com.alura.literalura.dto.DatosRespuesta;
import com.alura.literalura.model.Autor;
import com.alura.literalura.model.DatosLibro;
import com.alura.literalura.model.Libro;
import com.alura.literalura.repository.AutorRepository;
import com.alura.literalura.repository.LibroRepository;
import com.alura.literalura.service.ConsumoAPI;
import com.alura.literalura.service.ConvierteDatos;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Scanner;

@Component
public class Principal {
    private Scanner teclado = new Scanner(System.in);

    private static final String URL_BASE = "https://gutendex.com/books/";

    private ConsumoAPI consumoAPI = new ConsumoAPI();

    private ConvierteDatos conversor = new ConvierteDatos();

    @Autowired
    private LibroRepository libroRepository;

    @Autowired
    private AutorRepository autorRepository;

    public void muestraMenu() {
        int opcion = -1;
        while (opcion != 0) {
            System.out.println("""
                    BIENVENIDO A LITERALURA
                    ---------------------------
                    1 - Buscar libro por titulo
                    2 - Lista libros guardados
                    3 - Lista autores
                    4 - Autores vivos en un año
                    5 - Libros por idioma
                    0 - Salir
                    """);
            opcion = teclado.nextInt();
            teclado.nextLine();

            switch (opcion) {
                case 1:
                    buscarLibro();
                    break;
                case 2:
                    listarLibros();
                    break;
                case 3:
                    listarAutores();
                    break;
                case 4:
                    autoresVivosPorAnio();
                    break;
                case 5:
                    librosPorIdioma();
                    break;
                case 0:
                    System.out.println("Saliendo.....");
                    break;
                default:
                    System.out.println("Opcion Invalida.");
            }
        }
    }

    private void buscarLibro() {
        System.out.println("Ingrese el titulo del libro que desea buscar: ");
        String titulo = teclado.nextLine();

        String json = consumoAPI.obtenerDatos(
                URL_BASE + "?search=" + titulo.replace(" ", "+")
        );

        // Validación por si la API devuelve vacío
        if (json == null || json.isBlank()) {
            System.out.println("No se obtuvo respuesta de la API");
            return;
        }

        DatosRespuesta datos = conversor.obtenerDatos(json, DatosRespuesta.class);

        Optional<DatosLibro> datosLibroOptional = datos.results().stream()
                .filter(l -> l.titulo().toUpperCase().contains(titulo.toUpperCase()))
                .findFirst();

        if (datosLibroOptional.isEmpty()) {
            System.out.println("No existe el libro que quiere buscar");
            return;
        }

        // 🔹 A partir de acá ya es seguro
        DatosLibro datosLibro = datosLibroOptional.get();

        // Verificar si el libro ya existe
        if (libroRepository.existsByTituloContainsIgnoreCase(datosLibro.titulo())) {
            System.out.println("El libro ya existe en el sistema");
            return;
        }

        // Tomamos el primer autor
        DatosAutor datosAutor = datosLibro.autores().get(0);

        Autor autor = autorRepository
                .findByNombreContainsIgnoreCase(datosAutor.nombre())
                .orElseGet(() -> autorRepository.save(new Autor(datosAutor)));

        Libro libro = new Libro(datosLibro, autor);
        libroRepository.save(libro);

        System.out.println("Libro encontrado y guardado con éxito:");
        System.out.println(libro.getTitulo() + " |Escrito por: " + libro.getAutor().getNombre() + "|Descargas totales: " + libro.getDescargas() + " |idioma: " + libro.getIdioma());
    }


    private void listarLibros() {
        List<Libro> libros = libroRepository.findAll();

        if (libros.isEmpty()) {
            System.out.println("No hay libros en la biblioteca");
            return;
        }

        libros.forEach(libro -> System.out.println(
                libro.getTitulo() +
                        " | Escrito por: " + libro.getAutor().getNombre() +
                        " | Descargas totales: " + libro.getDescargas() +
                        " | Idioma: " + libro.getIdioma()
        ));
    }

    private void listarAutores() {
        List<Autor> autores = autorRepository.findAll();

        if (autores.isEmpty()) {
            System.out.println("No hay autores en la biblioteca");
            return;
        }

        autores.forEach(autor -> System.out.println(
                "Autor: " + autor.getNombre() +
                        " | Año de nacimiento: " + autor.getNacimiento() +
                        " | Año de fallecimiento: " +
                        (autor.getFallecimiento() != null ? autor.getFallecimiento() : "Vivo")
        ));
    }

    private void autoresVivosPorAnio() {
        System.out.println("Ingese el año: ");
        int anio  = teclado.nextInt();
        teclado.nextLine();

        List<Autor> autores = autorRepository.findAll();

        List<Autor> vivos = autores.stream()
                .filter(a -> a.getNacimiento() != null && a.getNacimiento() <= anio)
                .filter(a -> a.getFallecimiento() == null || a.getFallecimiento() >= anio)
                .toList();
        if (vivos.isEmpty()) {
            System.out.println("No se encontraron autores vivos para ese año elegido.");
            return;
        }

        System.out.println("Autores vivos en el año " + anio + ":");
        System.out.println("-------------------------------------");

        vivos.forEach(autor -> System.out.println(
                "Autor: " + autor.getNombre() +
                        " | Año de nacimiento: " + autor.getNacimiento() +
                        " | Año de fallecimiento: " +
                        (autor.getFallecimiento() != null ? autor.getFallecimiento() : "Vivo")
        ));
    }

    private void librosPorIdioma() {
        System.out.println("""
                Ingrese el idioma en el que quiere su libro:
                es - Español
                en - Ingles
                pt _ Portugues
                """);
        String idioma = teclado.nextLine();

        List<Libro> libros = libroRepository.findAll().stream()
                .filter(l -> l.getIdioma().equalsIgnoreCase(idioma))
                .toList();
        if (libros.isEmpty()) {
            System.out.println("No hay libros en ese idioma.");
            return;
        }

        System.out.println("Libros disponibles en idioma '" + idioma + "':");
        System.out.println("----------------------------------------------");

        libros.forEach(libro -> System.out.println(
                libro.getTitulo() +
                        " | Escrito por: " + libro.getAutor().getNombre() +
                        " | Descargas totales: " + libro.getDescargas() +
                        " | Idioma: " + libro.getIdioma()
        ));
    }
}
