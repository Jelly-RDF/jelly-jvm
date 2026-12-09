package eu.neverblink.jelly.core

import eu.neverblink.jelly.core.RdfHandler.AnyStatementHandler
import eu.neverblink.jelly.core.helpers.*
import eu.neverblink.jelly.core.helpers.Mrl.*
import eu.neverblink.jelly.core.internal.NameDecoderImpl
import eu.neverblink.jelly.core.proto.v1.*
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

/** Tests for streams that take much more time or memory to read than their size: a value repeated
  * over millions of rows, or long prefixes used in many IRIs. The decoder must reject them.
  */
class DecoderResourceLimitsSpec extends AnyWordSpec, Matchers:

  /** Counts the statements instead of keeping them. */
  private final class CountingHandler extends AnyStatementHandler[Node]:
    var statements = 0L
    override def handleTriple(subject: Node, predicate: Node, `object`: Node): Unit =
      statements += 1
    override def handleQuad(subject: Node, predicate: Node, `object`: Node, graph: Node): Unit =
      statements += 1

  private val options = RdfStreamOptions.newInstance()
    .setPhysicalType(PhysicalStreamType.TRIPLES)
    .setMaxNameTableSize(128)
    .setMaxPrefixTableSize(8)
    .setMaxDatatypeTableSize(8)
    .setVersion(JellyConstants.PROTO_VERSION_1_2_X)

  /** A Jelly-RDF 1.2 frame of one triple repeated in all of its rows. Only the first frame of a
    * stream has the options and lookup entries.
    */
  private def repeatedTriple(rows: Int, first: Boolean = true): RdfStreamFrame =
    // A run of 15 + (rows - 17) + 2 cells: all of them
    def column(nameId: Int) = RdfColumn.newInstance()
      .addLayouts(15)
      .addLayouts(rows - 17)
      .addNameIds(nameId)
      .addPrefixIds(1)
    val batch = RdfColumnBatch.newInstance()
      .setRowCount(rows)
      .setSubjects(column(1))
      .setPredicates(column(2))
      .setObjects(column(3))
    val frame = RdfStreamFrame.newInstance().setColumns(batch)
    if first then
      batch.addNames(
        RdfLookupEntryPacked.newInstance().setId(1).addValues("s").addValues("p").addValues("o"),
      )
      batch.addPrefixes(
        RdfLookupEntryPacked.newInstance().setId(1).addValues("https://example.org/"),
      )
      frame.addRows(RdfStreamRow.newInstance().setOptions(options))
    frame

  private def newDecoder(handler: CountingHandler) =
    MockConverterFactory.anyStatementDecoder(handler, JellyOptions.DEFAULT_SUPPORTED_OPTIONS)

  "a Jelly-RDF 1.2 stream" should {
    "accept a triple repeated up to the rows allowed without a check" in {
      val handler = CountingHandler()
      val rows = JellyConstants.ROWS_BEFORE_RATIO_CHECK.toInt
      newDecoder(handler).ingestFrame(repeatedTriple(rows))
      handler.statements shouldBe rows
    }

    "reject a triple repeated in more rows than allowed, before decoding them" in {
      val handler = CountingHandler()
      val error = intercept[RdfProtoDeserializationError] {
        newDecoder(handler).ingestFrame(
          repeatedTriple(JellyConstants.ROWS_BEFORE_RATIO_CHECK.toInt + 1),
        )
      }
      error.getMessage should include("statements per entry allowed")
      handler.statements shouldBe 0
    }

    "reject a triple repeated over many frames" in {
      val handler = CountingHandler()
      val decoder = newDecoder(handler)
      val rows = 1 << 16
      decoder.ingestFrame(repeatedTriple(rows))
      val error = intercept[RdfProtoDeserializationError] {
        for _ <- 1 until 100 do decoder.ingestFrame(repeatedTriple(rows, first = false))
      }
      error.getMessage should include("statements per entry allowed")
      handler.statements shouldBe JellyConstants.ROWS_BEFORE_RATIO_CHECK
    }
  }

  "the name decoder" should {
    val prefixLength = 100_000
    def nameDecoder() =
      val decoder = NameDecoderImpl[String](8, 8, (s: String) => s)
      for p <- 1 to 3 do decoder.updatePrefixes(p, s"https://$p/" + "a" * prefixLength)
      decoder.updateNames(1, "n")
      decoder

    "accept IRIs made of long prefixes up to the characters allowed without a check" in {
      val decoder = nameDecoder()
      val iris = (JellyConstants.IRI_CHARS_BEFORE_RATIO_CHECK / (prefixLength + 10)).toInt
      // 3 prefixes in turn: the name decoder caches only the last 2 IRIs of a name
      for i <- 0 until iris do decoder.decodeRaw(1 + i % 3, 1)
    }

    "reject IRIs made of long prefixes, many more characters than the entries had" in {
      val decoder = nameDecoder()
      val error = intercept[RdfProtoDeserializationError] {
        for i <- 0 until 10_000 do decoder.decodeRaw(1 + i % 3, 1)
      }
      error.getMessage should include("characters of IRIs")
    }

    "count the characters of the decoder that the lookups were reset in" in {
      // A Jelly-RDF 1.2 stream whose options are restated, which resets the lookups
      // Each restatement sends 30k characters of prefixes, which are used in 6300 IRIs of 10k
      // characters (63M, just under the characters allowed without a check): too many for the
      // whole stream, but not for each part between restatements.
      val handler = CountingHandler()
      val decoder = newDecoder(handler)
      val prefix = "https://example.org/" + "a" * 10_000
      def frame(withOptions: Boolean) =
        // 3 rows of the same name with 3 prefixes in turn
        val column = RdfColumn.newInstance().addNameIds(1).addNameIds(1).addNameIds(1)
          .addPrefixIds(1).addPrefixIds(2).addPrefixIds(3)
        val batch = RdfColumnBatch.newInstance()
          .setRowCount(3)
          .setSubjects(column)
          .setPredicates(column)
          .setObjects(column)
        if withOptions then
          batch.addNames(RdfLookupEntryPacked.newInstance().setId(1).addValues("n"))
          batch.addPrefixes(
            RdfLookupEntryPacked.newInstance().setId(1)
              .addValues(prefix + "1").addValues(prefix + "2").addValues(prefix + "3"),
          )
        val f = RdfStreamFrame.newInstance().setColumns(batch)
        if withOptions then f.addRows(RdfStreamRow.newInstance().setOptions(options))
        f
      val error = intercept[RdfProtoDeserializationError] {
        for _ <- 0 until 5 do
          decoder.ingestFrame(frame(withOptions = true))
          for _ <- 1 until 700 do decoder.ingestFrame(frame(withOptions = false))
      }
      error.getMessage should include("characters of IRIs")
    }
  }
