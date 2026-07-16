package work.lithos.plasma.collections


import org.ergoplatform.settings.ErgoAlgos.HF
import scorex.crypto.authds.avltree.batch._
import scorex.crypto.authds.avltree.batch.serialization.BatchAVLProverSerializer
import scorex.crypto.hash.{Blake2b256, Digest32}
import scorex.utils.Logger
import sigma.data.AvlTreeFlags
import work.lithos.plasma.{ByteConversion, PlasmaParameters}

/**
 * Basic key-value mapping with an underlying AVL Tree. PlasmaMaps represent temporary (non-persistent) AVL Trees.
 * @param flags AvlTreeFlags associated with this PlasmaMap
 * @param params PlasmaParameters used to apply certain settings to this PlasmaMap
 * @tparam K the Key type associated with this PlasmaMap
 * @tparam V the Value type associated with this PlasmaMap
 */
class PlasmaMap[K, V](override val flags: AvlTreeFlags, override val params: PlasmaParameters,
                      initProver: Option[BatchAVLProver[Digest32, Blake2b256.type]] = None)
                     (implicit val convertKey: ByteConversion[K], convertVal: ByteConversion[V]) extends PlasmaBase[K, V]{

  override var prover: BatchAVLProver[Digest32, Blake2b256.type] = {
    initProver.getOrElse(new BatchAVLProver[Digest32, Blake2b256.type](params.keySize, params.valueSizeOpt))
  }
  /**
   * Insert new key-value pairs into the PlasmaMap.
   * @param keyVals New, unique key-value pairs that will be inserted into the PlasmaMap
   * @return ProvenResult holding returned OpResults and associated Proof
   */
  override def insert(keyVals: (K, V)*): ProvenResult[V] = {
    val response = keyVals
      .map(kv =>
        OpResult (
          prover.performOneOperation(Insert(convertKey.toADKey(kv._1), convertVal.toADVal(kv._2)))
            .map(o => o.map(v => convertVal.convertFromBytes(v)))
        )
      )

    val proof = prover.generateProof()
    ProvenResult(response, Proof(proof))
  }
  /**
   * Update key-value pairs existing in the PlasmaMap.
   * @param newKeyVals Key-value pairs that will replace existing pairs in the PlasmaMap
   * @return ProvenResult holding returned OpResults and associated Proof
   */
  override def update(newKeyVals: (K, V)*): ProvenResult[V] = {
    val response = newKeyVals
      .map(kv =>
        OpResult (
          prover.performOneOperation(Update(convertKey.toADKey(kv._1), convertVal.toADVal(kv._2)))
            .map(o => o.map(v => convertVal.convertFromBytes(v)))
        )
      )
    val proof = prover.generateProof()
    ProvenResult(response, Proof(proof))
  }
  /**
   * Delete key-value pairs existing in the PlasmaMap
   * @param keys Keys to remove from the underlying PlasmaMap
   * @return ProvenResult holding returned OpResults and associated Proof
   */
  override def delete(keys: K*): ProvenResult[V] = {
    val response = keys
      .map(k =>
        OpResult (
          prover.performOneOperation(Remove(convertKey.toADKey(k)))
            .map(o => o.map(v => convertVal.convertFromBytes(v)))
        )
      )
    val proof = prover.generateProof()
    ProvenResult(response, Proof(proof))
  }

  /**
   * Look up values existing in the PlasmaMap
   * @param keys Keys to search for in the underlying PlasmaMap
   * @return ProvenResult holding returned OpResults and associated Proof
   */
  override def lookUp(keys: K*): ProvenResult[V] = {
    val response = keys
      .map(k =>
        OpResult(
          prover.performOneOperation(Lookup(convertKey.toADKey(k)))
            .map(o => o.map(v => convertVal.convertFromBytes(v)))
        )
      )
    val proof = prover.generateProof()
    ProvenResult(response, Proof(proof))
  }

  override def insertOrUpdate(keyVals: (K, V)*): ProvenResult[V] = {
    val response = keyVals
      .map(kv =>
        OpResult (
          prover.performOneOperation(InsertOrUpdate(convertKey.toADKey(kv._1), convertVal.toADVal(kv._2)))
            .map(o => o.map(v => convertVal.convertFromBytes(v)))
        )
      )

    val proof = prover.generateProof()
    ProvenResult(response, Proof(proof))
  }

  /**
   * Load this PlasmaMap with the key-values associated with the given Manifest
   *
   * NOTE: You MUST call prover.generateProof() on this PlasmaMap after calling this method in order
   * to ensure identical proofs and digests
   * @return This PlasmaMap, with its underlying AVL Tree modified and reconstructed using the Manifest
   */
  def loadManifest(manifest: Manifest): PlasmaMap[K, V] = {
    implicit val hf: HF = Blake2b256
    implicit val logger: Logger = Logger.Default
    val plamaSerializer = new BatchAVLProverSerializer[Digest32, Blake2b256.type]()

    val treeManifest = plamaSerializer.manifestFromBytes(manifest.bytes, params.keySize)
    val subTrees = manifest.subTrees.map(t => plamaSerializer.subtreeFromBytes(t, params.keySize))

    prover = plamaSerializer.combine((treeManifest.get, subTrees.map(_.get)), params.keySize, params.valueSizeOpt).getOrElse(throw new ProverCreationException)
    this
  }

  /**
   * Copy this PlasmaMap into a new PlasmaMap object using the underlying tree manifest
   * @param optFlags Optional flags to set on the new PlasmaMap. Defaults to copying the flags from the current PlasmaMap.
   * @param optParams Optional parameters to set on the new PlasmaMap. Defaults to copying the parameters from the current PlasmaMap.
   * @return A new PlasmaMap with the exact same key-values and digest as the current PlasmaMap
   */
  def copy(optFlags: Option[AvlTreeFlags] = None, optParams: Option[PlasmaParameters] = None): PlasmaMap[K, V] = {
    val treeCopy = new PlasmaMap[K, V](optFlags.getOrElse(flags), optParams.getOrElse(params))
    treeCopy.loadManifest(getManifest())
    // NOTE: Calling prover.generateProof() is required in order to get duplicate proofs when comparing identical operations performed on a copy
    // and an original PlasmaMap
    treeCopy.prover.generateProof()
    treeCopy
  }

}

object PlasmaMap {
  def apply[K, V](flags: AvlTreeFlags, params: PlasmaParameters)
                 (implicit convertKey: ByteConversion[K], convertVal: ByteConversion[V]): PlasmaMap[K, V] = {
    new PlasmaMap[K, V](flags, params)
  }

  /**
   * Create an empty PlasmaMap using byte arrays, default parameters and given flag settings.
   * @param flags AvlTreeFlags to pass for creation.
   * @return Newly formed and empty `PlasmaMap[Array[Byte], Array[Byte]]` with `PlasmaParameters.default` params
   *         and given flags
   */
  def empty(flags: AvlTreeFlags): PlasmaMap[Array[Byte], Array[Byte]] = {
    new PlasmaMap[Array[Byte], Array[Byte]](flags, PlasmaParameters.default)
  }

  /**
   * Create an empty PlasmaMap using byte arrays and with default parameters and flags
   * @return Newly formed and empty `PlasmaMap[Array[Byte], Array[Byte]]` with `PlasmaParameters.default` params
   *         and AllOperationsAllowed flag
   */
  def empty: PlasmaMap[Array[Byte], Array[Byte]] = {
    new PlasmaMap[Array[Byte], Array[Byte]](AvlTreeFlags.AllOperationsAllowed, PlasmaParameters.default)
  }
}
